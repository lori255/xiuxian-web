package com.xiuxian.game.exploration.dto;

public record ExploreChoiceResponse(
        String code,
        String label,
        Integer risk,
        Long costSpiritStone,
        String rewardJson
) {
}
