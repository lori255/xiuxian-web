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
        assertAllowed(username, null);
    }

    public void assertAllowed(String username, String clientIp) {
        if (Boolean.TRUE.equals(redisTemplate.hasKey(pairLockKey(username, clientIp)))
                || Boolean.TRUE.equals(redisTemplate.hasKey(ipLockKey(clientIp)))) {
            throw new BusinessException("登录失败次数过多，请稍后再试");
        }
    }

    public void recordFailure(String username) {
        recordFailure(username, null);
    }

    public void recordFailure(String username, String clientIp) {
        incrementWindowed(usernameFailureKey(username), window);
        long pairFailures = incrementWindowed(pairFailureKey(username, clientIp), window);
        long ipFailures = incrementWindowed(ipFailureKey(clientIp), window);
        if (pairFailures >= maxFailures) {
            redisTemplate.opsForValue().set(pairLockKey(username, clientIp), "1", lockDuration);
            redisTemplate.delete(pairFailureKey(username, clientIp));
        }
        if (ipFailures >= Math.max(maxFailures, maxFailures * 5L)) {
            redisTemplate.opsForValue().set(ipLockKey(clientIp), "1", lockDuration);
            redisTemplate.delete(ipFailureKey(clientIp));
        }
    }

    private long incrementWindowed(String key, Duration ttl) {
        Long failures = redisTemplate.opsForValue().increment(key);
        if (failures != null && failures == 1L) {
            redisTemplate.expire(key, ttl);
        }
        return failures == null ? 0L : failures;
    }

    public void recordSuccess(String username) {
        recordSuccess(username, null);
    }

    public void recordSuccess(String username, String clientIp) {
        redisTemplate.delete(usernameFailureKey(username));
        redisTemplate.delete(pairFailureKey(username, clientIp));
        redisTemplate.delete(pairLockKey(username, clientIp));
        redisTemplate.delete(ipFailureKey(clientIp));
        redisTemplate.delete(ipLockKey(clientIp));
    }

    private String usernameFailureKey(String username) {
        return "auth:login:fail:username:" + normalize(username);
    }

    private String pairFailureKey(String username, String clientIp) {
        return "auth:login:fail:pair:" + normalize(username) + ":" + normalizeClientIp(clientIp);
    }

    private String pairLockKey(String username, String clientIp) {
        return "auth:login:lock:pair:" + normalize(username) + ":" + normalizeClientIp(clientIp);
    }

    private String ipFailureKey(String clientIp) {
        return "auth:login:fail:ip:" + normalizeClientIp(clientIp);
    }

    private String ipLockKey(String clientIp) {
        return "auth:login:lock:ip:" + normalizeClientIp(clientIp);
    }

    private String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeClientIp(String clientIp) {
        return clientIp == null || clientIp.isBlank() ? "unknown" : clientIp.trim().toLowerCase(Locale.ROOT);
    }
}
