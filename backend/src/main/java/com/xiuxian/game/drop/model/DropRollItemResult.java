package com.xiuxian.game.drop.model;

public record DropRollItemResult(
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
