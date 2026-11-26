package com.fitmix.analysis.api;

import com.fitmix.analysis.domain.AnalysisTaskStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AnalysisHistoryResponse(List<Entry> items, boolean hasMore) {
    public record Entry(UUID id, String sourceFilename, AnalysisTaskStatus status, Instant createdAt) { }
}
