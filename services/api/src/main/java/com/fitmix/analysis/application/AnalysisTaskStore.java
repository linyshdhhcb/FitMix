package com.fitmix.analysis.application;

import com.fitmix.analysis.domain.AnalysisResult;
import com.fitmix.analysis.domain.AnalysisLibraryItem;
import com.fitmix.analysis.domain.AnalysisResultType;
import com.fitmix.analysis.domain.AnalysisTask;
import com.fitmix.analysis.domain.AnalysisTaskStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnalysisTaskStore {
    void create(AnalysisTask task, List<AnalysisResult> results);

    Optional<AnalysisTask> findById(UUID taskId);

    Optional<AnalysisTask> findByIdAndUserId(UUID taskId, UUID userId);

    List<AnalysisTask> findByUserId(UUID userId, int limit, long offset);

    List<AnalysisResult> findResults(UUID taskId);

    void saveToLibrary(UUID resultId, Instant now);

    List<AnalysisLibraryItem> findLibrary(UUID userId, AnalysisResultType type);

    boolean markProcessing(UUID taskId, Instant now);

    void markResultProcessing(UUID taskId, AnalysisResultType type, Instant now);

    void markResultCompleted(UUID taskId, AnalysisResultType type, String objectKey, Instant now);

    void markResultFailed(UUID taskId, AnalysisResultType type, String errorCode, Instant now);

    void updateTaskStatus(UUID taskId, AnalysisTaskStatus status, Instant now);
}
