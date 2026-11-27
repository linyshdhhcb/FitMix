package com.fitmix.generation.persistence;

import com.fitmix.generation.domain.OutfitGenerationRun;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Mapper
public interface OutfitGenerationRunMapper {
    @Insert("""
            INSERT INTO outfit_generation_run (id, user_id, prompt, status, created_at)
            VALUES (#{id}, #{userId}, #{prompt}, 'PROCESSING', #{now})
            """)
    void start(@Param("id") UUID id, @Param("userId") UUID userId, @Param("prompt") String prompt,
               @Param("now") Instant now);

    @Update("""
            UPDATE outfit_generation_run SET status = 'COMPLETED', finished_at = #{now}
            WHERE id = #{id} AND status = 'PROCESSING'
            """)
    int complete(@Param("id") UUID id, @Param("now") Instant now);

    @Update("""
            UPDATE outfit_generation_run SET status = 'FAILED', error_code = #{code}, finished_at = #{now}
            WHERE id = #{id} AND status = 'PROCESSING'
            """)
    void fail(@Param("id") UUID id, @Param("code") String errorCode, @Param("now") Instant now);

    @Select("""
            SELECT id, prompt, status, error_code, created_at, finished_at
            FROM outfit_generation_run WHERE user_id = #{userId}
            ORDER BY created_at DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<OutfitGenerationRun> findByUser(@Param("userId") UUID userId, @Param("limit") int limit,
                                        @Param("offset") long offset);
}
