package com.fitmix.analysis.persistence;

import com.fitmix.analysis.application.AnalysisTaskStore;
import com.fitmix.analysis.domain.AnalysisLibraryItem;
import com.fitmix.analysis.domain.AnalysisResult;
import com.fitmix.analysis.domain.AnalysisResultStatus;
import com.fitmix.analysis.domain.AnalysisResultType;
import com.fitmix.analysis.domain.AnalysisTask;
import com.fitmix.analysis.domain.AnalysisTaskStatus;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MyBatisAnalysisTaskStore implements AnalysisTaskStore {
    private final AnalysisTaskMapper taskMapper;
    private final AnalysisResultMapper resultMapper;

    public MyBatisAnalysisTaskStore(AnalysisTaskMapper taskMapper, AnalysisResultMapper resultMapper) {
        this.taskMapper = taskMapper;
        this.resultMapper = resultMapper;
    }

    @Override
    public void create(AnalysisTask task, List<AnalysisResult> results) {
        taskMapper.insert(toEntity(task));
        results.forEach(result -> resultMapper.insert(toEntity(result)));
    }

    @Override
    public Optional<AnalysisTask> findById(UUID taskId) {
        return Optional.ofNullable(taskMapper.selectById(taskId)).map(this::toDomain);
    }

    @Override
    public Optional<AnalysisTask> findByIdAndUserId(UUID taskId, UUID userId) {
        return Optional.ofNullable(taskMapper.findByIdAndUserId(taskId, userId)).map(this::toDomain);
    }

    @Override
    public List<AnalysisTask> findByUserId(UUID userId, int limit, long offset) {
        return taskMapper.findByUserId(userId, limit, offset).stream().map(this::toDomain).toList();
    }

    @Override
    public List<AnalysisResult> findResults(UUID taskId) {
        return resultMapper.findByTaskId(taskId).stream().map(this::toDomain).toList();
    }

    @Override
    public void saveToLibrary(UUID resultId, Instant now) {
        resultMapper.saveToLibrary(resultId, now);
    }

    @Override
    public List<AnalysisLibraryItem> findLibrary(UUID userId, AnalysisResultType type) {
        return resultMapper.findLibrary(userId, type.name());
    }

    @Override
    public boolean markProcessing(UUID taskId, Instant now) {
        return taskMapper.markProcessing(taskId, now) == 1;
    }

    @Override
    public void markResultProcessing(UUID taskId, AnalysisResultType type, Instant now) {
        resultMapper.markProcessing(taskId, type.name(), now);
    }

    @Override
    public void markResultCompleted(UUID taskId, AnalysisResultType type, String objectKey, Instant now) {
        resultMapper.markCompleted(taskId, type.name(), objectKey, now);
    }

    @Override
    public void markResultFailed(UUID taskId, AnalysisResultType type, String errorCode, Instant now) {
        resultMapper.markFailed(taskId, type.name(), errorCode, now);
    }

    @Override
    public void updateTaskStatus(UUID taskId, AnalysisTaskStatus status, Instant now) {
        taskMapper.updateStatus(taskId, status.name(), now);
    }

    private AnalysisTaskEntity toEntity(AnalysisTask task) {
        AnalysisTaskEntity entity = new AnalysisTaskEntity();
        entity.setId(task.id());
        entity.setUserId(task.userId());
        entity.setSourceObjectKey(task.sourceObjectKey());
        entity.setSourceFilename(task.sourceFilename());
        entity.setMediaType(task.mediaType());
        entity.setSizeBytes(task.sizeBytes());
        entity.setStatus(task.status().name());
        entity.setCreatedAt(task.createdAt());
        entity.setUpdatedAt(task.updatedAt());
        return entity;
    }

    private AnalysisResultEntity toEntity(AnalysisResult result) {
        AnalysisResultEntity entity = new AnalysisResultEntity();
        entity.setId(result.id());
        entity.setTaskId(result.taskId());
        entity.setResultType(result.type().name());
        entity.setStatus(result.status().name());
        entity.setObjectKey(result.objectKey());
        entity.setErrorCode(result.errorCode());
        entity.setAttemptCount(result.attemptCount());
        entity.setCreatedAt(result.createdAt());
        entity.setUpdatedAt(result.updatedAt());
        return entity;
    }

    private AnalysisTask toDomain(AnalysisTaskEntity entity) {
        return new AnalysisTask(
                entity.getId(), entity.getUserId(), entity.getSourceObjectKey(),
                entity.getSourceFilename(), entity.getMediaType(), entity.getSizeBytes(),
                AnalysisTaskStatus.valueOf(entity.getStatus()), entity.getCreatedAt(), entity.getUpdatedAt()
        );
    }

    private AnalysisResult toDomain(AnalysisResultEntity entity) {
        return new AnalysisResult(
                entity.getId(), entity.getTaskId(), AnalysisResultType.valueOf(entity.getResultType()),
                AnalysisResultStatus.valueOf(entity.getStatus()), entity.getObjectKey(), entity.getErrorCode(),
                entity.getAttemptCount(), entity.getCreatedAt(), entity.getUpdatedAt(), entity.isSavedToLibrary()
        );
    }
}
