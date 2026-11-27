package com.fitmix.analysis.api;

import com.fitmix.analysis.domain.AnalysisResultStatus;
import com.fitmix.analysis.domain.AnalysisResultType;

public record AnalysisResultResponse(
        AnalysisResultType type,
        AnalysisResultStatus status,
        String imageUrl,
        String filename,
        boolean savedToLibrary,
        String errorCode,
        int attemptCount
) {
}
