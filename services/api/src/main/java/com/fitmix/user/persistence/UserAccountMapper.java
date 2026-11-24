package com.fitmix.user.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.Instant;
import java.util.UUID;

@Mapper
public interface UserAccountMapper extends BaseMapper<UserAccountEntity> {

    @Update("""
            MERGE INTO app_user AS target
            USING (VALUES (#{id}, #{email}, 'ACTIVE', #{now}, #{now}))
                AS source(id, email, status, created_at, updated_at)
            ON target.email = source.email
            WHEN NOT MATCHED THEN
                INSERT (id, email, status, created_at, updated_at)
                VALUES (source.id, source.email, source.status, source.created_at, source.updated_at)
            """)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("email") String email,
            @Param("now") Instant now
    );

    @Select("""
            SELECT id, email, status, created_at, updated_at
            FROM app_user
            WHERE email = #{email}
            """)
    UserAccountEntity findByEmail(@Param("email") String email);

    @Select("""
            SELECT id, email, status, created_at, updated_at
            FROM app_user
            WHERE id = #{id}
            """)
    UserAccountEntity findById(@Param("id") UUID id);
}
