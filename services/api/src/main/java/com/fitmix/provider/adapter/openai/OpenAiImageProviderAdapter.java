package com.fitmix.provider.adapter.openai;

import com.fitmix.provider.application.ImageProviderAdapter;
import com.fitmix.provider.application.ImageProviderTimeoutException;
import com.fitmix.provider.config.OpenAiProviderProperties;
import com.fitmix.provider.domain.GeneratedImage;
import com.fitmix.provider.domain.GenerationBackground;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationOperation;
import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ReferenceImage;
import com.fitmix.provider.domain.ResolvedGenerationCommand;
import com.fitmix.storage.application.ObjectStoragePort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "fitmix.provider.openai.enabled", havingValue = "true")
public class OpenAiImageProviderAdapter implements ImageProviderAdapter {
    private static final Set<String> INPUT_MEDIA_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final RestClient restClient;
    private final ObjectStoragePort objectStorage;

    // 必须显式标注：类中有两个构造函数，Spring 无法自动推断该用哪一个。
    @Autowired
    public OpenAiImageProviderAdapter(OpenAiProviderProperties properties, ObjectStoragePort objectStorage) {
        this(createClient(properties), objectStorage);
    }

    OpenAiImageProviderAdapter(RestClient restClient, ObjectStoragePort objectStorage) {
        this.restClient = restClient;
        this.objectStorage = objectStorage;
    }

    @Override
    public String providerId() {
        return "openai";
    }

    @Override
    public boolean supports(ResolvedGenerationCommand resolved) {
        GenerationCommand command = resolved.command();
        if (!resolved.model().startsWith("gpt-image-2") && !resolved.model().equals("chatgpt-image-latest")) {
            return false;
        }
        if (command.count() < 1 || command.count() > 10 || command.referenceImages().size() > 16) {
            return false;
        }
        if (command.referenceImages().stream().anyMatch(image -> !INPUT_MEDIA_TYPES.contains(image.mediaType()))) {
            return false;
        }
        return switch (command.operation()) {
            case GENERATE -> command.referenceImages().isEmpty();
            case EDIT -> !command.referenceImages().isEmpty();
        };
    }

    @Override
    public GenerationResult generate(ResolvedGenerationCommand resolved) {
        try {
            ResponseEntity<OpenAiImagesResponse> response = resolved.command().operation() == GenerationOperation.EDIT
                    ? edit(resolved)
                    : generateNew(resolved);
            OpenAiImagesResponse body = response.getBody();
            if (body == null || body.data() == null || body.data().isEmpty()) {
                throw new OpenAiProviderException("OpenAI returned no image");
            }
            List<GeneratedImage> images = new ArrayList<>();
            for (OpenAiImageData item : body.data()) {
                if (item.b64Json() == null || item.b64Json().isBlank()) {
                    throw new OpenAiProviderException("OpenAI returned an image without content");
                }
                try {
                    images.add(new GeneratedImage(Base64.getDecoder().decode(item.b64Json()), "image/png"));
                } catch (IllegalArgumentException exception) {
                    throw new OpenAiProviderException("OpenAI returned invalid image content", exception);
                }
            }
            return new GenerationResult(
                    providerId(), resolved.model(), images, response.getHeaders().getFirst("x-request-id")
            );
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();
            if (status == 408 || status == 504 || status == 522 || status == 524) {
                throw new ImageProviderTimeoutException(exception);
            }
            throw new OpenAiProviderException(
                    "OpenAI request failed with HTTP " + status, exception
            );
        } catch (ResourceAccessException exception) {
            Throwable cause = exception.getMostSpecificCause();
            if (cause instanceof HttpTimeoutException || cause instanceof SocketTimeoutException) {
                throw new ImageProviderTimeoutException(exception);
            }
            throw exception;
        }
    }

    private ResponseEntity<OpenAiImagesResponse> generateNew(ResolvedGenerationCommand resolved) {
        GenerationCommand command = resolved.command();
        Map<String, Object> body = commonFields(resolved);
        return restClient.post()
                .uri("/v1/images/generations")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(OpenAiImagesResponse.class);
    }

    private ResponseEntity<OpenAiImagesResponse> edit(ResolvedGenerationCommand resolved) {
        GenerationCommand command = resolved.command();
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        commonFields(resolved).forEach(body::add);
        for (ReferenceImage reference : command.referenceImages()) {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(reference.mediaType()));
            byte[] content = reference.inlineContent();
            if (content == null) content = objectStorage.get(reference.objectKey());
            body.add("image[]", new HttpEntity<>(
                    new NamedByteArrayResource(content, filename(reference)),
                    headers
            ));
        }
        return restClient.post()
                .uri("/v1/images/edits")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .toEntity(OpenAiImagesResponse.class);
    }

    private Map<String, Object> commonFields(ResolvedGenerationCommand resolved) {
        GenerationCommand command = resolved.command();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("model", resolved.model());
        fields.put("prompt", command.prompt());
        fields.put("n", command.count());
        fields.put("output_format", "png");
        if (command.size() != null && !command.size().isBlank()) {
            fields.put("size", command.size());
        }
        if (command.quality() != null && !command.quality().isBlank()) {
            fields.put("quality", command.quality());
        }
        fields.put("background", background(command.background()));
        return fields;
    }

    private String background(GenerationBackground background) {
        return background.name().toLowerCase(Locale.ROOT);
    }

    private String filename(ReferenceImage image) {
        String extension = switch (image.mediaType()) {
            case "image/jpeg" -> ".jpg";
            case "image/webp" -> ".webp";
            default -> ".png";
        };
        return image.role().name().toLowerCase(Locale.ROOT) + extension;
    }

    private static RestClient createClient(OpenAiProviderProperties properties) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new IllegalStateException("OPENAI_API_KEY is required when the OpenAI provider is enabled");
        }
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(stripTrailingSlash(properties.baseUrl()))
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey());
        if (properties.organization() != null && !properties.organization().isBlank()) {
            builder.defaultHeader("OpenAI-Organization", properties.organization());
        }
        if (properties.project() != null && !properties.project().isBlank()) {
            builder.defaultHeader("OpenAI-Project", properties.project());
        }
        return builder.build();
    }

    private static String stripTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "https://api.openai.com";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    record OpenAiImagesResponse(List<OpenAiImageData> data) {
    }

    record OpenAiImageData(@com.fasterxml.jackson.annotation.JsonProperty("b64_json") String b64Json) {
    }

    private static final class NamedByteArrayResource extends ByteArrayResource {
        private final String filename;

        private NamedByteArrayResource(byte[] content, String filename) {
            super(content);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
