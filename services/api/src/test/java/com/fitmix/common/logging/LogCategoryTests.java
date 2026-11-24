package com.fitmix.common.logging;

import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LogCategoryTests {

    @Test
    void mapsModulePackagesToTheirOwnCategory() {
        assertThat(LogCategory.of("com.fitmix.auth.application.AuthService")).isEqualTo("auth");
        assertThat(LogCategory.of("com.fitmix.wardrobe.api.WardrobeController")).isEqualTo("wardrobe");
        assertThat(LogCategory.of("com.fitmix.analysis.application.AnalysisTaskWorker")).isEqualTo("analysis");
        assertThat(LogCategory.of("com.fitmix.provider.adapter.openai.OpenAiImageProviderAdapter")).isEqualTo("provider");
        assertThat(LogCategory.of("com.fitmix.storage.adapter.S3ObjectStorage")).isEqualTo("storage");
        assertThat(LogCategory.of("com.fitmix.user.application.UserService")).isEqualTo("user");
    }

    @Test
    void fallsBackToAppForFrameworkAndUnknownLoggers() {
        assertThat(LogCategory.of("org.springframework.web.servlet.DispatcherServlet")).isEqualTo("app");
        assertThat(LogCategory.of("com.fitmix")).isEqualTo("app");
        assertThat(LogCategory.of((String) null)).isEqualTo("app");
    }

    @Test
    void explicitMdcCategoryWins() {
        LoggingEvent event = event("com.fitmix.auth.application.AuthService", "api");
        assertThat(LogCategory.of(event)).isEqualTo("api");
    }

    @Test
    void rejectsUnsafeMdcValues() {
        assertThat(LogCategory.of(event("com.fitmix.auth.application.AuthService", "../../etc/passwd")))
                .isEqualTo("app");
        assertThat(LogCategory.of(event("com.fitmix.auth.application.AuthService", "Auth")))
                .isEqualTo("auth");
    }

    private static LoggingEvent event(String loggerName, String mdcCategory) {
        LoggingEvent event = new LoggingEvent();
        event.setLoggerName(loggerName);
        event.setMDCPropertyMap(Map.of(LogCategory.MDC_KEY, mdcCategory));
        return event;
    }
}
