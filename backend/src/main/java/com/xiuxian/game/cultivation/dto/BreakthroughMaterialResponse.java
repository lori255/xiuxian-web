package com.xiuxian.game.cultivation.dto;

public record BreakthroughMaterialResponse(
        String code,
        String name,
        String itemType,
        String rarity,
        int requiredQuantity,
        int ownedQuantity,
        boolean sufficient,
        String sourceText
) {
}
