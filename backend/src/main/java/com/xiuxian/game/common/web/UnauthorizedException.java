package com.xiuxian.game.common.web;

public class UnauthorizedException extends RuntimeException {

    private final String code;

    public UnauthorizedException(String message, String code) {
        super(message);
        this.code = code == null || code.isBlank() ? "UNAUTHORIZED" : code;
    }

    public String getCode() {
        return code;
    }
}
