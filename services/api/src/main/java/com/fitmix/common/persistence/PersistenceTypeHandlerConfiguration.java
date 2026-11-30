package com.fitmix.common.persistence;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusPropertiesCustomizer;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Picks the MyBatis type handlers that match the configured database.
 *
 * <p>PostgreSQL has native UUID and timestamp with time zone columns, so the default handlers bind
 * those values as objects. SQLite has neither, and the driver rejects object binding, so its values
 * are stored as text. The dialect is chosen from the JDBC URL, which means switching databases only
 * needs a different DATABASE_URL.</p>
 *
 * <p>Each dialect keeps its handlers in its own subpackage because MyBatis registers every handler
 * below the given package, nested ones included. Sharing a parent package would let the SQLite text
 * handlers win on PostgreSQL and bind instants as strings.</p>
 */
@Configuration(proxyBeanMethods = false)
public class PersistenceTypeHandlerConfiguration {

    public static final String POSTGRESQL_HANDLERS_PACKAGE = "com.fitmix.common.persistence.postgresql";
    public static final String SQLITE_HANDLERS_PACKAGE = "com.fitmix.common.persistence.sqlite";
    private static final String SQLITE_URL_PREFIX = "jdbc:sqlite:";

    @Bean
    MybatisPlusPropertiesCustomizer fitmixTypeHandlers(DataSourceProperties dataSourceProperties) {
        return properties -> properties.setTypeHandlersPackage(
                typeHandlerPackageFor(dataSourceProperties.getUrl()));
    }

    public static boolean isSqlite(String jdbcUrl) {
        return jdbcUrl != null && jdbcUrl.startsWith(SQLITE_URL_PREFIX);
    }

    static String typeHandlerPackageFor(String jdbcUrl) {
        return isSqlite(jdbcUrl) ? SQLITE_HANDLERS_PACKAGE : POSTGRESQL_HANDLERS_PACKAGE;
    }
}
