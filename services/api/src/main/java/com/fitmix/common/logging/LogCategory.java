package com.fitmix.common.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * 日志类别：决定 {@code logs/yyyy-MM-dd/<类别>/<类别>.log} 中的目录与文件名。
 *
 * <p>类别优先取 MDC 中的 {@value #MDC_KEY}，否则由 logger 名称推断，
 * 因此业务代码只需使用 {@code LoggerFactory.getLogger(...)} 即可落到对应模块目录。
 */
public final class LogCategory {
    public static final String MDC_KEY = "logCategory";

    private static final String BASE_PACKAGE = "com.fitmix.";
    private static final String DEFAULT_CATEGORY = "app";
    private static final Set<String> MODULES = Set.of("auth", "user", "wardrobe", "analysis", "provider", "storage");
    private static final Pattern SAFE = Pattern.compile("[a-z0-9][a-z0-9-]{0,31}");

    private LogCategory() {
    }

    public static String of(ILoggingEvent event) {
        String explicit = event.getMDCPropertyMap() == null ? null : event.getMDCPropertyMap().get(MDC_KEY);
        if (explicit != null && !explicit.isBlank()) {
            return sanitize(explicit);
        }
        return of(event.getLoggerName());
    }

    public static String of(String loggerName) {
        if (loggerName == null || !loggerName.startsWith(BASE_PACKAGE)) {
            return DEFAULT_CATEGORY;
        }
        String rest = loggerName.substring(BASE_PACKAGE.length());
        int dot = rest.indexOf('.');
        String head = dot < 0 ? rest : rest.substring(0, dot);
        if (MODULES.contains(head) || "api".equals(head) || "common".equals(head)) {
            return head;
        }
        return DEFAULT_CATEGORY;
    }

    /** 类别会拼进文件路径，只接受安全字符，避免 MDC 被注入路径穿越片段。 */
    public static String sanitize(String candidate) {
        String value = candidate.trim().toLowerCase();
        return SAFE.matcher(value).matches() ? value : DEFAULT_CATEGORY;
    }
}
