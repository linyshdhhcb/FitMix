package com.fitmix.wardrobe.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.UUID;

@Mapper
public interface WardrobeItemMapper extends BaseMapper<WardrobeItemEntity> {
    @Select("""
            SELECT id, user_id, original_filename, original_object_key, media_type,
                   size_bytes, status, created_at, updated_at
            FROM wardrobe_item
            WHERE user_id = #{userId}
            ORDER BY created_at DESC
            """)
    List<WardrobeItemEntity> findByUserId(@Param("userId") UUID userId);

    @Select("""
            SELECT id, user_id, original_filename, original_object_key, media_type,
                   size_bytes, status, created_at, updated_at
            FROM wardrobe_item
            WHERE id = #{id} AND user_id = #{userId}
            """)
    WardrobeItemEntity findByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);
}
