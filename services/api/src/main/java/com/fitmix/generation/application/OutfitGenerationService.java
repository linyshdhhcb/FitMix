package com.fitmix.generation.application;

import com.fitmix.generation.domain.OutfitWork;
import com.fitmix.generation.domain.OutfitGenerationRun;
import com.fitmix.provider.application.ImageGenerationPort;
import com.fitmix.provider.application.ImageProviderTimeoutException;
import com.fitmix.provider.domain.GeneratedImage;
import com.fitmix.provider.domain.GenerationBackground;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationOperation;
import com.fitmix.provider.domain.GenerationPurpose;
import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ReferenceImage;
import com.fitmix.provider.domain.ReferenceImageRole;
import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.config.StorageProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class OutfitGenerationService {
    private static final Logger log = LoggerFactory.getLogger(OutfitGenerationService.class);
    private static final Duration OUTCOME_WINDOW = Duration.ofHours(1);
    private static final String DEFAULT_PROMPT = "Create a polished full-body fashion look by combining the supplied face, garment, pose and background references. Preserve the selected person's identity, garment details, pose and scene composition. Do not add text or logos.";

    private final OutfitWorkStore store;
    private final ImageGenerationPort imageGeneration;
    private final ObjectStoragePort objectStorage;
    private final StorageProperties storageProperties;
    private final Clock clock;

    public OutfitGenerationService(
            OutfitWorkStore store,
            ImageGenerationPort imageGeneration,
            ObjectStoragePort objectStorage,
            StorageProperties storageProperties,
            Clock clock
    ) {
        this.store = store;
        this.imageGeneration = imageGeneration;
        this.objectStorage = objectStorage;
        this.storageProperties = storageProperties;
        this.clock = clock;
    }

    public OutfitWork generate(UUID userId, String prompt, List<GenerationImage> images) {
        List<GenerationImage> inputs = images == null ? List.of() : images.stream().filter(image -> image != null).toList();
        if (inputs.isEmpty()) {
            throw new InvalidOutfitGenerationException("至少选择一张人脸、服装、姿势或背景素材");
        }
        if (inputs.size() > 16) {
            throw new InvalidOutfitGenerationException("最多选择 16 张参考图片");
        }
        inputs.forEach(this::validate);
        String normalizedPrompt = prompt == null || prompt.isBlank() ? DEFAULT_PROMPT : prompt.trim();
        UUID workId = UUID.randomUUID();
        store.startRun(workId, userId, normalizedPrompt, clock.instant());
        List<String> inputKeys = new ArrayList<>();
        String outputKey = null;
        try {
            List<ReferenceImage> references = new ArrayList<>();
            List<OutfitWork.OutfitWorkReference> storedReferences = new ArrayList<>();
            for (GenerationImage image : inputs) {
                String extension = extensionFor(image.mediaType());
                String key = "users/%s/generations/%s/input-%s.%s".formatted(
                        userId, workId, image.role().name().toLowerCase(Locale.ROOT), extension
                );
                objectStorage.put(key, image.content(), image.size(), image.mediaType());
                inputKeys.add(key);
                references.add(new ReferenceImage(key, image.mediaType(), image.role()));
                String filename = displayFilename(image, extension);
                storedReferences.add(new OutfitWork.OutfitWorkReference(
                        image.role(), key, filename, image.mediaType(), image.size()
                ));
            }

            GenerationCommand command = new GenerationCommand(
                    GenerationPurpose.OUTFIT,
                    GenerationOperation.EDIT,
                    normalizedPrompt,
                    references,
                    1,
                    "1024x1024",
                    "high",
                    GenerationBackground.AUTO,
                    null,
                    null,
                    workId.toString()
            );
            GenerationResult result = imageGeneration.generate(command);
            GeneratedImage generated = result.images().getFirst();
            outputKey = "users/%s/works/%s.%s".formatted(userId, workId, extensionFor(generated.mediaType()));
            byte[] content = generated.content();
            objectStorage.put(outputKey, new ByteArrayInputStream(content), content.length, generated.mediaType());

            OutfitWork work = new OutfitWork(
                    workId, userId, outputKey, generated.mediaType(), content.length,
                    result.provider(), result.model(), normalizedPrompt, clock.instant(), storedReferences
            );
            store.save(work);
            log.info("Outfit work {} generated for user {} with {} references", workId, userId, references.size());
            return work;
        } catch (RuntimeException exception) {
            cleanup(inputKeys);
            if (outputKey != null) cleanup(List.of(outputKey));
            try {
                store.failRun(workId, exception instanceof ImageProviderTimeoutException
                        ? "PROVIDER_TIMEOUT" : "GENERATION_FAILED", clock.instant());
            } catch (RuntimeException persistenceFailure) {
                exception.addSuppressed(persistenceFailure);
            }
            throw exception;
        }
    }

    public List<OutfitGenerationRun> history(UUID userId, int limit, long offset) {
        // A process may have stopped after submitting a billable request. Report uncertainty without retrying it.
        Instant cutoff = clock.instant().minus(OUTCOME_WINDOW);
        return store.findRuns(userId, limit, offset).stream()
                .map(run -> run.status() == OutfitGenerationRun.Status.PROCESSING && run.createdAt().isBefore(cutoff)
                        ? run.withoutConfirmedOutcome() : run)
                .toList();
    }

    public List<OutfitWork> list(UUID userId) {
        return store.findByUserId(userId);
    }

    public OutfitWork get(UUID userId, UUID workId) {
        return store.findByIdAndUserId(workId, userId).orElseThrow(OutfitWorkNotFoundException::new);
    }

    public byte[] image(UUID userId, UUID workId) {
        return objectStorage.get(get(userId, workId).objectKey());
    }

    public OutfitWork.OutfitWorkReference reference(UUID userId, UUID workId, ReferenceImageRole role) {
        return get(userId, workId).references().stream()
                .filter(reference -> reference.role() == role)
                .findFirst()
                .orElseThrow(OutfitWorkNotFoundException::new);
    }

    public byte[] referenceImage(OutfitWork.OutfitWorkReference reference) {
        return objectStorage.get(reference.objectKey());
    }

    private void validate(GenerationImage image) {
        if (image.role() == null || image.content() == null) {
            throw new InvalidOutfitGenerationException("参考素材不完整");
        }
        if (image.mediaType() == null || !List.of("image/jpeg", "image/png", "image/webp").contains(image.mediaType())) {
            throw new InvalidOutfitGenerationException("只支持 JPEG、PNG 或 WebP 图片");
        }
        if (image.size() <= 0 || image.size() > storageProperties.maxUploadBytes()) {
            throw new InvalidOutfitGenerationException("参考图片为空或超过上传大小限制");
        }
    }

    private void cleanup(List<String> keys) {
        for (String key : keys) {
            try { objectStorage.delete(key); } catch (RuntimeException ignored) { }
        }
    }

    private String extensionFor(String mediaType) {
        return switch (mediaType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> "jpg";
            case "image/webp" -> "webp";
            default -> "png";
        };
    }

    private String displayFilename(GenerationImage image, String extension) {
        String fallback = image.role().name().toLowerCase(Locale.ROOT) + "." + extension;
        String filename = image.filename() == null || image.filename().isBlank() ? fallback : image.filename();
        filename = filename.replace('\\', '/');
        filename = filename.substring(filename.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "_").trim();
        if (filename.isBlank()) filename = fallback;
        return filename.length() <= 255 ? filename : filename.substring(0, 255);
    }
}
