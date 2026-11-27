package com.fitmix.provider.adapter.openai;

import com.fitmix.provider.application.ImageProviderTimeoutException;
import com.fitmix.provider.domain.GenerationBackground;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationOperation;
import com.fitmix.provider.domain.GenerationPurpose;
import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ReferenceImage;
import com.fitmix.provider.domain.ReferenceImageRole;
import com.fitmix.provider.domain.ResolvedGenerationCommand;
import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.application.StoredObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAiImageProviderAdapterTests {
    private HttpServer server;
    private CapturedRequest captured;
    private OpenAiImageProviderAdapter adapter;
    private int responseStatus = 200;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/images/generations", this::respond);
        server.createContext("/v1/images/edits", this::respond);
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        adapter = new OpenAiImageProviderAdapter(
                RestClient.builder()
                        .baseUrl(baseUrl)
                        .defaultHeader("Authorization", "Bearer test-key")
                        .build(),
                new StubObjectStorage()
        );
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void sendsJsonGenerationRequestAndDecodesBase64Result() {
        ResolvedGenerationCommand command = resolved(GenerationOperation.GENERATE, List.of());

        GenerationResult result = adapter.generate(command);

        assertEquals("/v1/images/generations", captured.path());
        assertTrue(captured.contentType().startsWith("application/json"));
        assertTrue(captured.body().contains("\"model\":\"gpt-image-2\""));
        assertTrue(captured.body().contains("\"background\":\"transparent\""));
        assertArrayEquals(new byte[]{4, 5, 6}, result.images().getFirst().content());
        assertEquals("request-123", result.providerRequestId());
    }

    @Test
    void sendsStoredReferenceImageAsMultipartEdit() {
        ResolvedGenerationCommand command = resolved(
                GenerationOperation.EDIT,
                List.of(new ReferenceImage("source/image.png", "image/png", ReferenceImageRole.SOURCE),
                        ReferenceImage.inline("style-bytes".getBytes(StandardCharsets.US_ASCII),
                                "image/jpeg", ReferenceImageRole.STYLE))
        );

        adapter.generate(command);

        assertEquals("/v1/images/edits", captured.path());
        assertTrue(captured.contentType().startsWith("multipart/form-data"));
        assertTrue(captured.body().contains("name=\"image[]\""));
        assertTrue(captured.body().contains("filename=\"source.png\""));
        assertTrue(captured.body().indexOf("filename=\"source.png\"")
                < captured.body().indexOf("filename=\"style.jpg\""));
        assertTrue(captured.body().contains("style-bytes"));
        assertTrue(captured.body().contains("name=\"model\""));
        assertTrue(captured.body().contains("gpt-image-2"));
    }

    @Test
    void mapsGatewayTimeoutToProviderTimeout() {
        responseStatus = 522;
        var command = resolved(GenerationOperation.GENERATE, List.of());
        assertThrows(ImageProviderTimeoutException.class, () -> adapter.generate(command));
    }

    @Test
    void rejectsEditWithoutReferenceBeforeCallingProvider() {
        assertTrue(!adapter.supports(resolved(GenerationOperation.EDIT, List.of())));
    }

    private ResolvedGenerationCommand resolved(
            GenerationOperation operation,
            List<ReferenceImage> references
    ) {
        GenerationCommand command = new GenerationCommand(
                GenerationPurpose.ANALYSIS_GARMENT,
                operation,
                "Extract the garment",
                references,
                1,
                "1024x1024",
                "high",
                GenerationBackground.TRANSPARENT,
                "openai",
                "gpt-image-2",
                "test-key"
        );
        return new ResolvedGenerationCommand(command, "openai", "gpt-image-2");
    }

    private void respond(HttpExchange exchange) throws IOException {
        byte[] request = exchange.getRequestBody().readAllBytes();
        captured = new CapturedRequest(
                exchange.getRequestURI().getPath(),
                exchange.getRequestHeaders().getFirst("Content-Type"),
                new String(request, StandardCharsets.ISO_8859_1)
        );
        String encoded = Base64.getEncoder().encodeToString(new byte[]{4, 5, 6});
        byte[] response = ("{\"data\":[{\"b64_json\":\"" + encoded + "\"}]}")
                .getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.getResponseHeaders().add("x-request-id", "request-123");
        exchange.sendResponseHeaders(responseStatus, response.length);
        exchange.getResponseBody().write(response);
        exchange.close();
    }

    private record CapturedRequest(String path, String contentType, String body) {
    }

    private static final class StubObjectStorage implements ObjectStoragePort {
        @Override
        public StoredObject put(String key, InputStream content, long contentLength, String mediaType) {
            throw new UnsupportedOperationException();
        }

        @Override
        public byte[] get(String key) {
            return new byte[]{1, 2, 3};
        }

        @Override
        public void delete(String key) {
            throw new UnsupportedOperationException();
        }
    }
}
