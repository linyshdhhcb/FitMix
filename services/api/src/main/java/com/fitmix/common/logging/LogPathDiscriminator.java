package com.fitmix.common.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.spi.ContextAwareBase;
import ch.qos.logback.core.sift.Discriminator;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 生成日志文件路径片段 {@code yyyy-MM-dd/<类别>/<类别>}，配合
 * {@code <file>${LOG_DIR}/${logPath}.log</file>} 得到 {@code logs/2026-11-24/auth/auth.log}。
 *
 * <p>日期在每条日志上重新计算，因此跨零点后自动切换到新目录，无需重启。
 * 设置 {@code category} 可固定类别（例如 error 汇总文件），否则按 logger 名称推断。
 */
public class LogPathDiscriminator extends ContextAwareBase implements Discriminator<ILoggingEvent> {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private String key;
    private String category;

    public void setKey(String key) {
        this.key = key;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    @Override
    public String getKey() {
        return key;
    }

    @Override
    public String getDiscriminatingValue(ILoggingEvent event) {
        String value = category == null || category.isBlank()
                ? LogCategory.of(event)
                : LogCategory.sanitize(category);
        String date = LocalDate.now().format(DATE_FORMAT);
        return date + "/" + value + "/" + value;
    }

    @Override
    public void start() {
        // 无内部状态需要初始化。
    }

    @Override
    public void stop() {
        // 无内部状态需要释放。
    }

    @Override
    public boolean isStarted() {
        return true;
    }
}
