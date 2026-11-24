package com.fitmix.common.logging;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LogMaskingTests {

    @Test
    void keepsOnlyFirstCharacterAndDomain() {
        assertThat(LogMasking.email("alice@example.com")).isEqualTo("a***@example.com");
        assertThat(LogMasking.email("a@example.com")).isEqualTo("a***@example.com");
    }

    @Test
    void trimsWhitespaceBeforeMasking() {
        assertThat(LogMasking.email("  bob@example.com  ")).isEqualTo("b***@example.com");
    }

    @Test
    void hidesValuesThatAreNotEmailAddresses() {
        assertThat(LogMasking.email("@example.com")).isEqualTo("***");
        assertThat(LogMasking.email("alice@")).isEqualTo("***");
        assertThat(LogMasking.email("alice")).isEqualTo("***");
    }

    @Test
    void reportsMissingValueAsDash() {
        assertThat(LogMasking.email(null)).isEqualTo("-");
        assertThat(LogMasking.email("   ")).isEqualTo("-");
    }
}
