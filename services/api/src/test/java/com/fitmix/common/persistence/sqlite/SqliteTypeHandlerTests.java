package com.fitmix.common.persistence.sqlite;

import org.apache.ibatis.type.JdbcType;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SqliteTypeHandlerTests {

    private final UuidTypeHandler uuidHandler = new UuidTypeHandler();
    private final InstantTypeHandler instantHandler = new InstantTypeHandler();

    @Test
    void roundTripsUuidsAndInstantsThroughTextColumns() throws Exception {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-01-02T03:04:05.123456Z");

        withSampleTable(connection -> {
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO sample (id, created_at) VALUES (?, ?)")) {
                uuidHandler.setParameter(insert, 1, id, JdbcType.OTHER);
                instantHandler.setParameter(insert, 2, createdAt, JdbcType.OTHER);
                insert.executeUpdate();
            }
            try (PreparedStatement select = connection.prepareStatement("SELECT id, created_at FROM sample");
                 ResultSet rows = select.executeQuery()) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString("id")).isEqualTo(id.toString());
                assertThat(rows.getString("created_at")).isEqualTo("2026-01-02T03:04:05.123456Z");
                assertThat(uuidHandler.getNullableResult(rows, "id")).isEqualTo(id);
                assertThat(instantHandler.getNullableResult(rows, "created_at")).isEqualTo(createdAt);
            }
        });
    }

    @Test
    void sortsInstantsChronologicallyByTheStoredText() throws Exception {
        Instant early = Instant.parse("2026-01-01T00:00:00.000001Z");
        Instant middle = Instant.parse("2026-01-01T00:00:00.000002Z");
        Instant late = Instant.parse("2026-02-01T00:00:00.000000Z");

        withSampleTable(connection -> {
            insert(connection, UUID.randomUUID(), late);
            insert(connection, UUID.randomUUID(), early);
            insert(connection, UUID.randomUUID(), middle);

            List<Instant> ordered = new ArrayList<>();
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT created_at FROM sample ORDER BY created_at ASC");
                 ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    ordered.add(instantHandler.getNullableResult(rows, 1));
                }
            }
            assertThat(ordered).containsExactly(early, middle, late);
        });
    }

    @Test
    void truncatesSubMicrosecondPrecisionInsteadOfFailing() throws Exception {
        Instant precise = Instant.parse("2026-01-02T03:04:05.123456789Z");

        withSampleTable(connection -> {
            insert(connection, UUID.randomUUID(), precise);

            try (PreparedStatement select = connection.prepareStatement("SELECT created_at FROM sample");
                 ResultSet rows = select.executeQuery()) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo("2026-01-02T03:04:05.123456Z");
                assertThat(instantHandler.getNullableResult(rows, 1))
                        .isEqualTo(Instant.parse("2026-01-02T03:04:05.123456Z"));
            }
        });
    }

    @Test
    void returnsNullForNullColumns() throws Exception {
        withSampleTable(connection -> {
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO sample (id, created_at) VALUES (?, ?)")) {
                insert.setString(1, UUID.randomUUID().toString());
                insert.setNull(2, java.sql.Types.VARCHAR);
                insert.executeUpdate();
            }
            try (PreparedStatement select = connection.prepareStatement("SELECT created_at FROM sample");
                 ResultSet rows = select.executeQuery()) {
                assertThat(rows.next()).isTrue();
                assertThat(instantHandler.getNullableResult(rows, 1)).isNull();
            }
        });
    }

    private void insert(Connection connection, UUID id, Instant createdAt) throws Exception {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO sample (id, created_at) VALUES (?, ?)")) {
            uuidHandler.setParameter(insert, 1, id, JdbcType.OTHER);
            instantHandler.setParameter(insert, 2, createdAt, JdbcType.OTHER);
            insert.executeUpdate();
        }
    }

    private void withSampleTable(SqliteWork work) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE sample (id TEXT PRIMARY KEY, created_at TEXT)");
            }
            work.run(connection);
        }
    }

    @FunctionalInterface
    private interface SqliteWork {
        void run(Connection connection) throws Exception;
    }
}
