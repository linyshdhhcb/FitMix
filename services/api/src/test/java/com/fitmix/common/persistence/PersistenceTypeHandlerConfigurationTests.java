package com.fitmix.common.persistence;

import org.apache.ibatis.type.TypeHandlerRegistry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PersistenceTypeHandlerConfigurationTests {

    @Test
    void usesSqliteHandlersForSqliteUrls() {
        assertThat(PersistenceTypeHandlerConfiguration.typeHandlerPackageFor("jdbc:sqlite:./data/fitmix.db"))
                .isEqualTo(PersistenceTypeHandlerConfiguration.SQLITE_HANDLERS_PACKAGE);
        assertThat(PersistenceTypeHandlerConfiguration.typeHandlerPackageFor(
                "jdbc:sqlite:file:fitmix-test?mode=memory&cache=shared"))
                .isEqualTo(PersistenceTypeHandlerConfiguration.SQLITE_HANDLERS_PACKAGE);
    }

    @Test
    void usesPostgresqlHandlersForPostgresqlUrls() {
        assertThat(PersistenceTypeHandlerConfiguration.typeHandlerPackageFor(
                "jdbc:postgresql://localhost:5432/fitmix"))
                .isEqualTo(PersistenceTypeHandlerConfiguration.POSTGRESQL_HANDLERS_PACKAGE);
    }

    @Test
    void fallsBackToPostgresqlHandlersWhenTheUrlIsMissingOrUnknown() {
        assertThat(PersistenceTypeHandlerConfiguration.typeHandlerPackageFor(null))
                .isEqualTo(PersistenceTypeHandlerConfiguration.POSTGRESQL_HANDLERS_PACKAGE);
        assertThat(PersistenceTypeHandlerConfiguration.typeHandlerPackageFor("jdbc:h2:mem:fitmix"))
                .isEqualTo(PersistenceTypeHandlerConfiguration.POSTGRESQL_HANDLERS_PACKAGE);
    }

    @Test
    void sqlitePackageRegistersTheTextHandlers() {
        TypeHandlerRegistry registry = new TypeHandlerRegistry();
        registry.register(PersistenceTypeHandlerConfiguration.SQLITE_HANDLERS_PACKAGE);

        assertThat(registry.getTypeHandler(UUID.class))
                .isInstanceOf(com.fitmix.common.persistence.sqlite.UuidTypeHandler.class);
        assertThat(registry.getTypeHandler(Instant.class))
                .isInstanceOf(com.fitmix.common.persistence.sqlite.InstantTypeHandler.class);
    }

    @Test
    void postgresqlPackageNeverRegistersTheSqliteTextHandlers() {
        TypeHandlerRegistry registry = new TypeHandlerRegistry();
        registry.register(PersistenceTypeHandlerConfiguration.POSTGRESQL_HANDLERS_PACKAGE);

        assertThat(registry.getTypeHandler(UUID.class))
                .isInstanceOf(com.fitmix.common.persistence.postgresql.UuidTypeHandler.class);
        assertThat(registry.getTypeHandler(Instant.class))
                .isNotInstanceOf(com.fitmix.common.persistence.sqlite.InstantTypeHandler.class);
    }
}
