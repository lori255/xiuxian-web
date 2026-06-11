package com.xiuxian.game.cost.model;

public record CostConsumeTargetCommand(
        String costOwnerType,
        Long costOwnerId,
        String costOwnerCode,
        String targetType,
        Long targetId,
        String targetCode,
        Integer quantity,
        String bindType,
        Long sourceRuleId,
        Long sourceRuleItemId,
        String sourceCostMode
) {
}
