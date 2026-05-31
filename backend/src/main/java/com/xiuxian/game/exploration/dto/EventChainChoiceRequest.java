package com.xiuxian.game.exploration.dto;

public record EventChainChoiceRequest(
        Long chainId,
        String choiceCode,
        Integer expectedStep
) {
}
