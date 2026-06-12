package com.xiuxian.game.admin.dto;

import jakarta.validation.constraints.NotNull;

public record ToggleEnabledRequest(
        @NotNull(message = "enabled 不能为空")
        Boolean enabled
) {
}
