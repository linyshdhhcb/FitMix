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
public interface AnalysisTaskMapper extends BaseMapper<AnalysisTaskEntity> {
    @Select("""
            SELECT id, user_id, source_object_key, source_filename, media_type,
                   size_bytes, status, created_at, updated_at
            FROM analysis_task
            WHERE id = #{id} AND user_id = #{userId}
            """)
    AnalysisTaskEntity findByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);

    @Select("""
            SELECT id, user_id, source_object_key, source_filename, media_type,
                   size_bytes, status, created_at, updated_at
            FROM analysis_task
            WHERE user_id = #{userId}
            ORDER BY created_at DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<AnalysisTaskEntity> findByUserId(@Param("userId") UUID userId,
                                       @Param("limit") int limit, @Param("offset") long offset);

    @Update("""
            UPDATE analysis_task
            SET status = 'PROCESSING', updated_at = #{now}
            WHERE id = #{id} AND status = 'PENDING'
            """)
    int markProcessing(@Param("id") UUID id, @Param("now") Instant now);

    @Update("""
            UPDATE analysis_task SET status = #{status}, updated_at = #{now} WHERE id = #{id}
            """)
    int updateStatus(@Param("id") UUID id, @Param("status") String status, @Param("now") Instant now);
}
