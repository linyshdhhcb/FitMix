package com.fitmix.auth.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.Instant;
import java.util.UUID;

@Mapper
public interface EmailLoginChallengeMapper extends BaseMapper<EmailLoginChallengeEntity> {

    @Select("""
            SELECT id, normalized_email, code_digest, status, expires_at, attempts, sent_at, consumed_at
            FROM email_login_challenge
            WHERE normalized_email = #{normalizedEmail}
              AND status IN ('PENDING', 'SENT')
            ORDER BY sent_at DESC
            LIMIT 1
            """)
    EmailLoginChallengeEntity findLatestActive(@Param("normalizedEmail") String normalizedEmail);

    @Select("""
            SELECT id, normalized_email, code_digest, status, expires_at, attempts, sent_at, consumed_at
            FROM email_login_challenge
            WHERE normalized_email = #{normalizedEmail}
              AND status = 'SENT'
            ORDER BY sent_at DESC
            LIMIT 1
            """)
    EmailLoginChallengeEntity findLatestSent(@Param("normalizedEmail") String normalizedEmail);

    @Select("""
            SELECT COUNT(*)
            FROM email_login_challenge
            WHERE normalized_email = #{normalizedEmail}
              AND status IN ('PENDING', 'SENT')
              AND sent_at >= #{since}
            """)
    long countActiveSince(
            @Param("normalizedEmail") String normalizedEmail,
            @Param("since") Instant since
    );

    @Update("UPDATE email_login_challenge SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") UUID id, @Param("status") String status);

    @Update("""
            UPDATE email_login_challenge
            SET attempts = attempts + 1,
                status = CASE WHEN attempts + 1 >= #{maxAttempts} THEN 'LOCKED' ELSE status END
            WHERE id = #{id} AND status = 'SENT'
            """)
    int recordFailedAttempt(@Param("id") UUID id, @Param("maxAttempts") int maxAttempts);

    @Update("""
            UPDATE email_login_challenge
            SET status = 'CONSUMED', consumed_at = #{consumedAt}
            WHERE id = #{id} AND status = 'SENT'
            """)
    int consumeIfSent(@Param("id") UUID id, @Param("consumedAt") Instant consumedAt);
}
