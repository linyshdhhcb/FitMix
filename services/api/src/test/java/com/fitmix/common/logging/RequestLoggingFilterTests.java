package com.fitmix.common.logging;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class RequestLoggingFilterTests {
    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @Test
    void skipsHealthProbeRequests() {
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/actuator/health"))).isTrue();
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/actuator/health/liveness"))).isTrue();
    }

    @Test
    void logsBusinessRequests() {
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/api/v1/wardrobe/items"))).isFalse();
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("POST", "/api/v1/auth/email-codes"))).isFalse();
    }
}
