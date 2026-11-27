package com.fitmix.analysis.domain;

import java.time.Instant;
import java.util.UUID;

public record AnalysisLibraryItem(
        UUID id, UUID taskId, String sourceFilename, String objectKey, Instant savedAt
) {
}
