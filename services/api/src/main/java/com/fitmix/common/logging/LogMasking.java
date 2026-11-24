package com.fitmix.common.logging;

/**
 * 日志脱敏：日志中只出现不可直接使用的标识，避免邮箱等个人信息以明文长期留存。
 */
public final class LogMasking {
    private static final String MASK = "***";
    private static final String UNKNOWN = "-";

    private LogMasking() {
    }

    /**
     * 保留邮箱首字符和域名，例如 {@code alice@example.com} 输出 {@code a***@example.com}。
     *
     * <p>既能定位同一账号的连续操作，又不会在日志中留下完整邮箱。
     */
    public static String email(String email) {
        if (email == null || email.isBlank()) {
            return UNKNOWN;
        }
        String value = email.trim();
        int at = value.lastIndexOf('@');
        if (at <= 0 || at == value.length() - 1) {
            return MASK;
        }
        return value.charAt(0) + MASK + value.substring(at);
    }
}
