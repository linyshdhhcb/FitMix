package com.fitmix.generation.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.UUID;

@Mapper
public interface OutfitWorkReferenceMapper extends BaseMapper<OutfitWorkReferenceEntity> {
    @Select("""
            SELECT id, work_id, role, object_key, filename, media_type, size_bytes
            FROM outfit_work_reference
            WHERE work_id = #{workId}
            ORDER BY role
            """)
    List<OutfitWorkReferenceEntity> findByWorkId(@Param("workId") UUID workId);
}
