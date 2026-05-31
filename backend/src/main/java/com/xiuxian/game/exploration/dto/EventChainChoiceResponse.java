package com.xiuxian.game.exploration.dto;

public record EventChainChoiceResponse(
        String code,
        String label,
        Integer risk,
        String effect,
        String routeTarget,
        String rewardJson
) {
}
