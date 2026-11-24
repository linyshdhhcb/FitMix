package com.fitmix.common.logging;

import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LogPathDiscriminatorTests {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final LogPathDiscriminator discriminator = new LogPathDiscriminator();

    @Test
    void buildsDatedCategoryPathFromLoggerName() {
        String today = LocalDate.now().format(DATE);

        assertThat(discriminator.getDiscriminatingValue(event("com.fitmix.auth.application.AuthService")))
                .isEqualTo(today + "/auth/auth");
    }

    @Test
    void honoursFixedCategoryForErrorLog() {
        String today = LocalDate.now().format(DATE);
        discriminator.setCategory("error");

        assertThat(discriminator.getDiscriminatingValue(event("com.fitmix.auth.application.AuthService")))
                .isEqualTo(today + "/error/error");
    }

    @Test
    void sanitizesFixedCategory() {
        discriminator.setCategory("../../etc");

        assertThat(discriminator.getDiscriminatingValue(event("com.fitmix.auth.application.AuthService")))
                .endsWith("/app/app");
    }

    private static LoggingEvent event(String loggerName) {
        LoggingEvent event = new LoggingEvent();
        event.setLoggerName(loggerName);
        // 避免 LoggingEvent 在没有 LoggerContext 时懒加载 MDC 适配器
        event.setMDCPropertyMap(Map.of());
        return event;
    }
}
