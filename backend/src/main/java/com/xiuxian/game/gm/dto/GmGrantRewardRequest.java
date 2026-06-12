package com.xiuxian.game.gm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record GmGrantRewardRequest(
        @NotNull(message = "玩家 ID 不能为空")
        Long playerId,

        @NotBlank(message = "发奖原因不能为空")
        String reason,

        @NotEmpty(message = "奖励内容不能为空")
        List<RewardItem> items
) {
    public record RewardItem(
            @NotBlank(message = "目标类型不能为空")
            String targetType,

            @NotBlank(message = "目标代码不能为空")
            String targetCode,

            @NotNull(message = "数量不能为空")
            @Positive(message = "数量必须大于 0")
            Integer quantity,

            String bindType
    ) {
    }
}
