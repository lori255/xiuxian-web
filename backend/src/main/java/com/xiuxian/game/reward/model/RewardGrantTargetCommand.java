package com.xiuxian.game.reward.model;

public record RewardGrantTargetCommand(
        String dropOwnerType,
        Long dropOwnerId,
        String dropOwnerCode,
        String targetType,
        Long targetId,
        String targetCode,
        Integer quantity,
        String bindType,
        Long sourceRuleId,
        Long sourceRuleItemId,
        String sourceDropMode
) {
}
