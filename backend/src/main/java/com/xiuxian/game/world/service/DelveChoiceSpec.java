package com.xiuxian.game.world.service;

/** 探幽复杂事件单个选项的解析结果。 */
public record DelveChoiceSpec(
        String code,
        String label,
        int risk,
        Long costSpiritStone,
        boolean hasReward,
        String rewardJson
) {
}
