package com.fitmix.analysis.api;

import com.fitmix.analysis.domain.AnalysisTaskStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AnalysisTaskResponse(
        UUID id,
        String sourceFilename,
        String sourceUrl,
        String mediaType,
        long sizeBytes,
        AnalysisTaskStatus status,
        List<AnalysisResultResponse> results,
        Instant createdAt,
        Instant updatedAt
) {
}
