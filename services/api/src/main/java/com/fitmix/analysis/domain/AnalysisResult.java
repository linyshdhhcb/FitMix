package com.fitmix.analysis.domain;

import java.time.Instant;
import java.util.UUID;

public record AnalysisResult(
        UUID id,
        UUID taskId,
        AnalysisResultType type,
        AnalysisResultStatus status,
        String objectKey,
        String errorCode,
        int attemptCount,
        Instant createdAt,
        Instant updatedAt,
        boolean savedToLibrary
) {
    public AnalysisResult(UUID id, UUID taskId, AnalysisResultType type, AnalysisResultStatus status,
                          String objectKey, String errorCode, int attemptCount, Instant createdAt, Instant updatedAt) {
        this(id, taskId, type, status, objectKey, errorCode, attemptCount, createdAt, updatedAt, false);
    }
}
