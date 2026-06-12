package com.xiuxian.game.gm.dto;

public record DeductResourceRequest(
        String targetType,
        String targetCode,
        int quantity,
        String reason
) {
}
