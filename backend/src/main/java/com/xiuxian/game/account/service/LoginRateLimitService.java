package com.xiuxian.game.account.service;

import com.xiuxian.game.common.web.BusinessException;
import java.time.Duration;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class LoginRateLimitService {

    private final StringRedisTemplate redisTemplate;
    private final int maxFailures;
    private final Duration window;
    private final Duration lockDuration;

    public LoginRateLimitService(
            StringRedisTemplate redisTemplate,
            @Value("${game.auth.login.max-failures:5}") int maxFailures,
            @Value("${game.auth.login.window-seconds:300}") long windowSeconds,
            @Value("${game.auth.login.lock-seconds:900}") long lockSeconds
    ) {
        this.redisTemplate = redisTemplate;
        this.maxFailures = maxFailures;
        this.window = Duration.ofSeconds(windowSeconds);
        this.lockDuration = Duration.ofSeconds(lockSeconds);
    }

    public void assertAllowed(String username) {
        if (Boolean.TRUE.equals(redisTemplate.hasKey(lockKey(username)))) {
            throw new BusinessException("登录失败次数过多，请稍后再试");
        }
    }

    public void recordFailure(String username) {
        String key = failureKey(username);
        Long failures = redisTemplate.opsForValue().increment(key);
        if (failures != null && failures == 1L) {
            redisTemplate.expire(key, window);
        }
        if (failures != null && failures >= maxFailures) {
            redisTemplate.opsForValue().set(lockKey(username), "1", lockDuration);
            redisTemplate.delete(key);
        }
    }

    public void recordSuccess(String username) {
        redisTemplate.delete(failureKey(username));
        redisTemplate.delete(lockKey(username));
    }

    private String failureKey(String username) {
        return "auth:login:fail:" + normalize(username);
    }

    private String lockKey(String username) {
        return "auth:login:lock:" + normalize(username);
    }

    private String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
