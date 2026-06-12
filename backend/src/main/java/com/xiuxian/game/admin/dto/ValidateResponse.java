package com.xiuxian.game.admin.dto;

import java.util.List;

public record ValidateResponse(
        boolean valid,
        List<String> errors
) {
    public static ValidateResponse ok() {
        return new ValidateResponse(true, List.of());
    }

    public static ValidateResponse invalid(String error) {
        return new ValidateResponse(false, List.of(error));
    }
}
