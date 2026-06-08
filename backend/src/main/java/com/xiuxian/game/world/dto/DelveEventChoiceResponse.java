package com.xiuxian.game.world.dto;

/** 探幽复杂事件的单个选项。 */
public record DelveEventChoiceResponse(
        String code,
        String label,
        Integer risk,
        Long costSpiritStone,
        String rewardHint
) {
}
