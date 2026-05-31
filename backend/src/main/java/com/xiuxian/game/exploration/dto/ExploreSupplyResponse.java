package com.xiuxian.game.exploration.dto;

public record ExploreSupplyResponse(
        Long itemTemplateId,
        String code,
        String name,
        String supplyType,
        Integer quantity,
        Integer riskReduction,
        String effectText
) {
}
