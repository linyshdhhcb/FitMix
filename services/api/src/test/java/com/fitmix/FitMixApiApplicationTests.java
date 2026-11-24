package com.fitmix;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import com.fitmix.user.application.UserAccountStore;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest
class FitMixApiApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserAccountStore userAccountStore;

    @Test
    void contextLoads() {
        Integer tableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'email_login_challenge'",
                Integer.class
        );
        assertThat(tableCount).isEqualTo(1);
        Integer userTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'app_user'",
                Integer.class
        );
        assertThat(userTableCount).isEqualTo(1);
    }

    @Test
    void userStoreFindsExistingAccountAfterInsert() {
        var created = userAccountStore.findOrCreateByEmail("integration@fitmix.test", java.time.Instant.now());
        var existing = userAccountStore.findOrCreateByEmail("integration@fitmix.test", java.time.Instant.now());

        assertThat(existing.id()).isEqualTo(created.id());
    }
}
