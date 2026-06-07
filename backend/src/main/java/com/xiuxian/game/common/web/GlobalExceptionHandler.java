package com.xiuxian.game.common.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Value("${spring.profiles.active:prod}")
    private String activeProfile;

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleBusinessException(BusinessException exception) {
        return ApiResponse.fail(exception.getMessage(), exception.getCode());
    }

    @ExceptionHandler(UnauthorizedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiResponse<Void> handleUnauthorizedException(UnauthorizedException exception) {
        return ApiResponse.fail(exception.getMessage(), exception.getCode());
    }

    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiResponse<Void> handleForbiddenException(ForbiddenException exception) {
        return ApiResponse.fail(exception.getMessage(), "FORBIDDEN");
    }

    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiResponse<Void> handleDuplicateKey(DuplicateKeyException exception) {
        log.warn("Duplicate key violation: {}", exception.getMessage());
        return ApiResponse.fail("数据已存在", "DUPLICATE_KEY");
    }

    @ExceptionHandler({PessimisticLockingFailureException.class, CannotAcquireLockException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiResponse<Void> handleLockingFailure(DataAccessException exception) {
        log.warn("Database locking failure: {}", exception.getMessage());
        return ApiResponse.fail("系统繁忙，请重试", "RETRYABLE_DATABASE_CONFLICT");
    }

    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiResponse<Void> handleDataAccessException(DataAccessException exception) {
        log.error("Database access error", exception);
        String message = isDevelopment()
            ? "数据库访问异常: " + exception.getMessage()
            : "数据库访问异常，请稍后重试";
        return ApiResponse.fail(message, "DATABASE_ERROR");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleIllegalArgument(IllegalArgumentException exception) {
        log.warn("Invalid argument: {}", exception.getMessage());
        return ApiResponse.fail(exception.getMessage(), "INVALID_ARGUMENT");
    }

    @ExceptionHandler(NullPointerException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleNullPointer(NullPointerException exception) {
        log.error("Null pointer exception", exception);
        String message = isDevelopment()
            ? "空指针异常: " + exception.getMessage()
            : "服务器内部错误，请稍后再试";
        return ApiResponse.fail(message, "NULL_POINTER");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleException(Exception exception) {
        log.error("Unhandled server exception", exception);

        String message = isDevelopment()
            ? "服务器错误: " + exception.getClass().getSimpleName() + " - " + exception.getMessage()
            : "服务器内部错误，请稍后再试";

        return ApiResponse.fail(message, "INTERNAL_ERROR");
    }

    private boolean isDevelopment() {
        return "dev".equalsIgnoreCase(activeProfile) || "local".equalsIgnoreCase(activeProfile);
    }
}
