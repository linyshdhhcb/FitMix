package com.fitmix.common.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.StatementCallback;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;

/**
 * Fails startup when SQLite is not enforcing foreign keys.
 *
 * <p>SQLite ignores foreign keys unless the connection enables them, and the switch is per
 * connection. Without it the {@code ON DELETE CASCADE} clauses in the schema would silently stop
 * cascading and leave orphan rows, so a missing {@code foreign_keys=on} has to fail loudly instead
 * of quietly losing integrity.</p>
 */
@Component
class SqliteForeignKeysVerifier implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SqliteForeignKeysVerifier.class);

    private final DataSourceProperties dataSourceProperties;
    private final JdbcTemplate jdbcTemplate;

    SqliteForeignKeysVerifier(DataSourceProperties dataSourceProperties, JdbcTemplate jdbcTemplate) {
        this.dataSourceProperties = dataSourceProperties;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!PersistenceTypeHandlerConfiguration.isSqlite(dataSourceProperties.getUrl())) {
            return;
        }
        Integer enabled = jdbcTemplate.execute((StatementCallback<Integer>) statement -> {
            try (ResultSet resultSet = statement.executeQuery("PRAGMA foreign_keys")) {
                return resultSet.next() ? resultSet.getInt(1) : null;
            }
        });
        if (enabled == null || enabled != 1) {
            throw new IllegalStateException(
                    "SQLite is not enforcing foreign keys; append foreign_keys=on to DATABASE_URL");
        }
        log.info("SQLite foreign key enforcement is on");
    }
}
