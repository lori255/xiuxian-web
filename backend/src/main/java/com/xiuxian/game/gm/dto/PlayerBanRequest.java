package com.xiuxian.game.gm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PlayerBanRequest(
        @NotBlank(message = "封禁原因不能为空")
        String reason,

        @NotNull(message = "封禁类型不能为空")
        String banType,

        java.time.LocalDateTime expiresAt
) {
}
