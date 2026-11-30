package com.example.booktalk.common;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimiterTest {

    @Test
    void checkBlocksWhenExceedingLimitAndIsolatesKeys() {
        RateLimiter limiter = new RateLimiter();
        ReflectionTestUtils.setField(limiter, "enabled", true);

        assertThatCode(() -> {
            limiter.check("user:1", 2, 60, "请求太频繁");
            limiter.check("user:1", 2, 60, "请求太频繁");
            limiter.check("user:2", 2, 60, "请求太频繁");
        }).doesNotThrowAnyException();

        assertThatThrownBy(() -> limiter.check("user:1", 2, 60, "请求太频繁"))
                .isInstanceOf(BizException.class)
                .hasMessage("请求太频繁");
    }

    @Test
    void checkAllowsAllWhenDisabled() {
        RateLimiter limiter = new RateLimiter();
        ReflectionTestUtils.setField(limiter, "enabled", false);

        assertThatCode(() -> {
            for (int i = 0; i < 10; i++) {
                limiter.check("user:1", 1, 60, "请求太频繁");
            }
        }).doesNotThrowAnyException();
    }
}
