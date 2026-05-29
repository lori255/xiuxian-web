package com.xiuxian.game.common.web;

public record ApiResponse<T>(boolean success, T data, String message, String code) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, "ok", "OK");
    }

    public static <T> ApiResponse<T> fail(String message) {
        return fail(message, "BUSINESS_ERROR");
    }

    public static <T> ApiResponse<T> fail(String message, String code) {
        return new ApiResponse<>(false, null, message, code == null || code.isBlank() ? "ERROR" : code);
    }
}
