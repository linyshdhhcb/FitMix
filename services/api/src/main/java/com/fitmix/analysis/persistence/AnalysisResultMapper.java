package com.fitmix.analysis.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Mapper
public interface AnalysisResultMapper extends BaseMapper<AnalysisResultEntity> {
    @Select("""
            SELECT id, task_id, result_type, status, object_key, error_code,
                   attempt_count, created_at, updated_at
            FROM analysis_result
            WHERE task_id = #{taskId}
            ORDER BY result_type
            """)
    List<AnalysisResultEntity> findByTaskId(@Param("taskId") UUID taskId);

    @Update("""
            UPDATE analysis_result
            SET status = 'PROCESSING', attempt_count = attempt_count + 1, updated_at = #{now}
            WHERE task_id = #{taskId} AND result_type = #{type}
            """)
    int markProcessing(@Param("taskId") UUID taskId, @Param("type") String type, @Param("now") Instant now);

    @Update("""
            UPDATE analysis_result
            SET status = 'COMPLETED', object_key = #{objectKey}, error_code = NULL, updated_at = #{now}
            WHERE task_id = #{taskId} AND result_type = #{type}
            """)
    int markCompleted(
            @Param("taskId") UUID taskId,
            @Param("type") String type,
            @Param("objectKey") String objectKey,
            @Param("now") Instant now
    );

    @Update("""
            UPDATE analysis_result
            SET status = 'FAILED', error_code = #{errorCode}, updated_at = #{now}
            WHERE task_id = #{taskId} AND result_type = #{type}
            """)
    int markFailed(
            @Param("taskId") UUID taskId,
            @Param("type") String type,
            @Param("errorCode") String errorCode,
            @Param("now") Instant now
    );
}
