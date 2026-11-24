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

    // PostgreSQL infers the column types of a standalone VALUES list on its own, so without the
    // explicit casts it typed created_at as text and refused to insert it into a
    // timestamp with time zone column.
    @Update("""
            MERGE INTO app_user AS target
            USING (VALUES (
                    CAST(#{id} AS UUID),
                    CAST(#{email} AS VARCHAR(320)),
                    CAST('ACTIVE' AS VARCHAR(32)),
                    CAST(#{now} AS TIMESTAMP WITH TIME ZONE),
                    CAST(#{now} AS TIMESTAMP WITH TIME ZONE)))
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
