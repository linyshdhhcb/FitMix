package com.fitmix.auth.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.Instant;
import java.util.UUID;

@Mapper
public interface AuthSessionMapper extends BaseMapper<AuthSessionEntity> {
    @Select("""
            SELECT id, user_id, refresh_token_digest, previous_refresh_token_digest,
                   client_type, device_name, created_at, last_used_at, expires_at, revoked_at
            FROM auth_session
            WHERE id = #{id}
            """)
    AuthSessionEntity findById(@Param("id") UUID id);

    @Update("""
            UPDATE auth_session
            SET previous_refresh_token_digest = refresh_token_digest,
                refresh_token_digest = #{newDigest},
                last_used_at = #{now},
                expires_at = #{expiresAt}
            WHERE id = #{id}
              AND refresh_token_digest = #{expectedDigest}
              AND revoked_at IS NULL
              AND expires_at > #{now}
            """)
    int rotate(
            @Param("id") UUID id,
            @Param("expectedDigest") String expectedDigest,
            @Param("newDigest") String newDigest,
            @Param("now") Instant now,
            @Param("expiresAt") Instant expiresAt
    );

    @Update("""
            UPDATE auth_session
            SET revoked_at = #{revokedAt}
            WHERE id = #{id} AND revoked_at IS NULL
            """)
    int revoke(@Param("id") UUID id, @Param("revokedAt") Instant revokedAt);
}
