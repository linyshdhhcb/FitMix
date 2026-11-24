package com.fitmix.analysis.domain;

import java.time.Instant;
import java.util.UUID;

public record AnalysisTask(
        UUID id,
        UUID userId,
        String sourceObjectKey,
        String sourceFilename,
        String mediaType,
        long sizeBytes,
        AnalysisTaskStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
