package com.fitmix.analysis.persistence;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;
import java.util.UUID;

@TableName("analysis_result")
public class AnalysisResultEntity {
    @TableId
    private UUID id;
    private UUID taskId;
    private String resultType;
    private String status;
    private String objectKey;
    private String errorCode;
    private int attemptCount;
    private Instant createdAt;
    private Instant updatedAt;
    @TableField(exist = false)
    private boolean savedToLibrary;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getTaskId() { return taskId; }
    public void setTaskId(UUID taskId) { this.taskId = taskId; }
    public String getResultType() { return resultType; }
    public void setResultType(String resultType) { this.resultType = resultType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public int getAttemptCount() { return attemptCount; }
    public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public boolean isSavedToLibrary() { return savedToLibrary; }
    public void setSavedToLibrary(boolean savedToLibrary) { this.savedToLibrary = savedToLibrary; }
}
