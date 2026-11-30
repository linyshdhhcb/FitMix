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

    // INSERT ... ON CONFLICT works on both PostgreSQL and SQLite. Unlike MERGE with a standalone
    // VALUES list, it lets each database infer the parameter types from the target table.
    @Update("""
            INSERT INTO app_user (id, email, status, created_at, updated_at)
            VALUES (#{id}, #{email}, 'ACTIVE', #{now}, #{now})
            ON CONFLICT (email) DO NOTHING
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
