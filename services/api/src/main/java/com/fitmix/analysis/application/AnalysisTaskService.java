package com.fitmix.analysis.application;

import com.fitmix.analysis.domain.AnalysisLibraryItem;
import com.fitmix.analysis.domain.AnalysisResult;
import com.fitmix.analysis.domain.AnalysisResultStatus;
import com.fitmix.analysis.domain.AnalysisResultType;
import com.fitmix.analysis.domain.AnalysisTask;
import com.fitmix.analysis.domain.AnalysisTaskStatus;
import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.config.StorageProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AnalysisTaskService {
    private static final Logger log = LoggerFactory.getLogger(AnalysisTaskService.class);

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final AnalysisTaskStore store;
    private final ObjectStoragePort objectStorage;
    private final StorageProperties storageProperties;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public AnalysisTaskService(
            AnalysisTaskStore store,
            ObjectStoragePort objectStorage,
            StorageProperties storageProperties,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.store = store;
        this.objectStorage = objectStorage;
        this.storageProperties = storageProperties;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public AnalysisTask create(
            UUID userId,
            String originalFilename,
            String mediaType,
            long size,
            InputStream content
    ) {
        validate(mediaType, size);
        UUID taskId = UUID.randomUUID();
        String sourceKey = "users/%s/analysis/%s/source.%s"
                .formatted(userId, taskId, EXTENSIONS.get(mediaType));
        objectStorage.put(sourceKey, content, size, mediaType);

        Instant now = clock.instant();
        AnalysisTask task = new AnalysisTask(
                taskId, userId, sourceKey, normalizeFilename(originalFilename), mediaType, size,
                AnalysisTaskStatus.PENDING, now, now
        );
        List<AnalysisResult> results = Arrays.stream(AnalysisResultType.values())
                .map(type -> new AnalysisResult(
                        UUID.randomUUID(), taskId, type, AnalysisResultStatus.PENDING,
                        null, null, 0, now, now
                ))
                .toList();
        try {
            store.create(task, results);
            eventPublisher.publishEvent(new AnalysisTaskCreatedEvent(taskId));
            log.info("Analysis task {} created for user {} ({} bytes, {})", taskId, userId, size, mediaType);
            return task;
        } catch (RuntimeException exception) {
            try {
                objectStorage.delete(sourceKey);
            } catch (RuntimeException cleanupFailure) {
                exception.addSuppressed(cleanupFailure);
            }
            log.error("Failed to create analysis task {} for user {}; source object removed", taskId, userId, exception);
            throw exception;
        }
    }

    public AnalysisTask get(UUID userId, UUID taskId) {
        return store.findByIdAndUserId(taskId, userId)
                .orElseThrow(AnalysisTaskNotFoundException::new);
    }

    @Transactional
    public AnalysisTask rerun(UUID userId, UUID taskId) {
        AnalysisTask original = get(userId, taskId);
        if (original.status() == AnalysisTaskStatus.PENDING || original.status() == AnalysisTaskStatus.PROCESSING) {
            throw new InvalidAnalysisImageException("请等待当前解析结束后再重新解析");
        }
        byte[] content = objectStorage.get(original.sourceObjectKey());
        return create(userId, original.sourceFilename(), original.mediaType(),
                content.length, new ByteArrayInputStream(content));
    }

    public List<AnalysisResult> results(UUID userId, UUID taskId) {
        get(userId, taskId);
        return store.findResults(taskId);
    }

    public List<AnalysisTask> history(UUID userId, int limit, long offset) {
        return store.findByUserId(userId, limit, offset);
    }

    public AnalysisImage sourceImage(UUID userId, UUID taskId) {
        AnalysisTask task = get(userId, taskId);
        return new AnalysisImage(objectStorage.get(task.sourceObjectKey()), task.mediaType(), task.sourceFilename());
    }

    public AnalysisImage resultImage(UUID userId, UUID taskId, AnalysisResultType type) {
        AnalysisResult result = completedResult(userId, taskId, type);
        return new AnalysisImage(
                objectStorage.get(result.objectKey()),
                mediaTypeFromKey(result.objectKey()),
                resultFilename(type, result.objectKey())
        );
    }

    public void saveToLibrary(UUID userId, UUID taskId, AnalysisResultType type) {
        AnalysisResult result = completedResult(userId, taskId, type);
        store.saveToLibrary(result.id(), clock.instant());
    }

    public List<AnalysisLibraryItem> library(UUID userId, AnalysisResultType type) {
        return store.findLibrary(userId, type);
    }

    public String resultFilename(AnalysisResultType type, String key) {
        return type.name().toLowerCase(Locale.ROOT) + extensionFromKey(key);
    }

    private AnalysisResult completedResult(UUID userId, UUID taskId, AnalysisResultType type) {
        return results(userId, taskId).stream()
                .filter(candidate -> candidate.type() == type)
                .filter(candidate -> candidate.status() == AnalysisResultStatus.COMPLETED)
                .findFirst()
                .orElseThrow(AnalysisTaskNotFoundException::new);
    }

    private void validate(String mediaType, long size) {
        if (mediaType == null || !EXTENSIONS.containsKey(mediaType)) {
            throw new InvalidAnalysisImageException("只支持 JPEG、PNG 或 WebP 图片");
        }
        if (size <= 0 || size > storageProperties.maxUploadBytes()) {
            throw new InvalidAnalysisImageException("图片为空或超过上传大小限制");
        }
    }

    private String normalizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "analysis-source";
        }
        String normalized = filename.replace('\\', '/');
        normalized = normalized.substring(normalized.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "_").trim();
        if (normalized.isBlank()) {
            return "analysis-source";
        }
        return normalized.length() <= 255 ? normalized : normalized.substring(normalized.length() - 255);
    }

    private String mediaTypeFromKey(String key) {
        return switch (extensionFromKey(key)) {
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".webp" -> "image/webp";
            default -> "image/png";
        };
    }

    private String extensionFromKey(String key) {
        int index = key.lastIndexOf('.');
        return index < 0 ? ".png" : key.substring(index).toLowerCase(Locale.ROOT);
    }
}
