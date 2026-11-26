package com.fitmix.generation.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.UUID;

@Mapper
public interface OutfitWorkMapper extends BaseMapper<OutfitWorkEntity> {
    @Select("""
            SELECT id, user_id, object_key, media_type, output_size_bytes, provider, model, prompt, created_at
            FROM outfit_work
            WHERE user_id = #{userId}
            ORDER BY created_at DESC
            """)
    List<OutfitWorkEntity> findByUserId(@Param("userId") UUID userId);

    @Select("""
            SELECT id, user_id, object_key, media_type, output_size_bytes, provider, model, prompt, created_at
            FROM outfit_work
            WHERE id = #{id} AND user_id = #{userId}
            """)
    OutfitWorkEntity findByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);
}
