package com.fitmix.analysis.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fitmix.analysis.domain.AnalysisLibraryItem;
import org.apache.ibatis.annotations.Insert;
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
                   attempt_count, created_at, updated_at,
                   EXISTS (SELECT 1 FROM analysis_library_item WHERE result_id = result.id) AS saved_to_library
            FROM analysis_result result
            WHERE task_id = #{taskId}
            ORDER BY result_type
            """)
    List<AnalysisResultEntity> findByTaskId(@Param("taskId") UUID taskId);

    @Insert("""
            INSERT INTO analysis_library_item (result_id, saved_at)
            VALUES (#{resultId}, #{now})
            ON CONFLICT DO NOTHING
            """)
    void saveToLibrary(@Param("resultId") UUID resultId, @Param("now") Instant now);

    @Select("""
            SELECT result.id, task.id AS task_id, task.source_filename, result.object_key, library.saved_at
            FROM analysis_library_item library
            JOIN analysis_result result ON result.id = library.result_id
            JOIN analysis_task task ON task.id = result.task_id
            WHERE task.user_id = #{userId} AND result.result_type = #{type}
            ORDER BY library.saved_at DESC, result.id DESC
            """)
    List<AnalysisLibraryItem> findLibrary(@Param("userId") UUID userId, @Param("type") String type);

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
