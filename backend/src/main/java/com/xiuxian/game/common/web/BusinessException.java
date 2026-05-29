package com.xiuxian.game.common.web;

public class BusinessException extends RuntimeException {

    private final String code;

    public BusinessException(String message) {
        this(message, "BUSINESS_ERROR");
    }

    public BusinessException(String message, String code) {
        super(message);
        this.code = code == null || code.isBlank() ? "BUSINESS_ERROR" : code;
    }

    public String getCode() {
        return code;
    }
}
