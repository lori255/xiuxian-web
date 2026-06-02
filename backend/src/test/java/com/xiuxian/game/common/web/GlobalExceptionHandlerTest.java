package com.xiuxian.game.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void businessExceptionUsesStableCode() {
        ApiResponse<Void> response = handler.handleBusinessException(new BusinessException("登录已失效", "AUTH_EXPIRED"));

        assertThat(response.success()).isFalse();
        assertThat(response.message()).isEqualTo("登录已失效");
        assertThat(response.code()).isEqualTo("AUTH_EXPIRED");
    }

    @Test
    void duplicateKeyUsesConflictCode() {
        ApiResponse<Void> response = handler.handleDuplicateKey(new DuplicateKeyException("duplicate"));

        assertThat(response.success()).isFalse();
        assertThat(response.message()).isEqualTo("数据已存在");
        assertThat(response.code()).isEqualTo("DUPLICATE_KEY");
    }

    @Test
    void deadlockUsesRetryableCode() {
        ApiResponse<Void> response = handler.handleDeadlock(new DeadlockLoserDataAccessException("deadlock", null));

        assertThat(response.success()).isFalse();
        assertThat(response.message()).isEqualTo("系统繁忙，请重试");
        assertThat(response.code()).isEqualTo("RETRYABLE_DATABASE_CONFLICT");
    }

    @Test
    void missingStaticResourceUsesNotFoundCode() {
        ApiResponse<Void> response = handler.handleNoResource(new NoResourceFoundException(HttpMethod.GET, "favicon.ico"));

        assertThat(response.success()).isFalse();
        assertThat(response.message()).isEqualTo("资源不存在");
        assertThat(response.code()).isEqualTo("RESOURCE_NOT_FOUND");
    }

    @Test
    void internalErrorDoesNotLeakExceptionMessage() {
        ApiResponse<Void> response = handler.handleException(new RuntimeException("raw database error"));

        assertThat(response.success()).isFalse();
        assertThat(response.message()).isEqualTo("服务器内部错误，请稍后再试");
        assertThat(response.code()).isEqualTo("INTERNAL_ERROR");
    }
}
