package com.xiuxian.game.admin.dto;

import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record SaveDraftRequest(
        @NotNull(message = "配置数据不能为空")
        Map<String, Object> data
) {
}
