package com.xiuxian.game.account.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.common.web.BusinessException;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class LoginRateLimitServiceTest {

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private LoginRateLimitService service;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        service = new LoginRateLimitService(redisTemplate, 3, 300, 900);
    }

    @Test
    void assertAllowedRejectsLockedUsername() {
        when(redisTemplate.hasKey("auth:login:lock:pair:tester:unknown")).thenReturn(true);

        assertThatThrownBy(() -> service.assertAllowed("Tester"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("登录失败次数过多，请稍后再试");
    }

    @Test
    void recordFailureSetsWindowOnFirstFailure() {
        when(valueOperations.increment("auth:login:fail:username:tester")).thenReturn(1L);
        when(valueOperations.increment("auth:login:fail:pair:tester:unknown")).thenReturn(1L);
        when(valueOperations.increment("auth:login:fail:ip:unknown")).thenReturn(1L);

        service.recordFailure("Tester");

        verify(redisTemplate).expire("auth:login:fail:username:tester", Duration.ofSeconds(300));
        verify(redisTemplate).expire("auth:login:fail:pair:tester:unknown", Duration.ofSeconds(300));
        verify(redisTemplate).expire("auth:login:fail:ip:unknown", Duration.ofSeconds(300));
    }

    @Test
    void recordFailureLocksUsernameAndIpPairWhenThresholdReached() {
        when(valueOperations.increment("auth:login:fail:username:tester")).thenReturn(3L);
        when(valueOperations.increment("auth:login:fail:pair:tester:unknown")).thenReturn(3L);
        when(valueOperations.increment("auth:login:fail:ip:unknown")).thenReturn(3L);

        service.recordFailure("Tester");

        verify(valueOperations).set("auth:login:lock:pair:tester:unknown", "1", Duration.ofSeconds(900));
        verify(redisTemplate).delete("auth:login:fail:pair:tester:unknown");
    }

    @Test
    void recordSuccessClearsFailureAndLockKeys() {
        service.recordSuccess("Tester");

        verify(redisTemplate).delete("auth:login:fail:username:tester");
        verify(redisTemplate).delete("auth:login:fail:pair:tester:unknown");
        verify(redisTemplate).delete("auth:login:lock:pair:tester:unknown");
    }
}
