package com.xiuxian.game.profession.dto;

public record RecipeMaterialResponse(
        String code,
        String name,
        String itemType,
        String rarity,
        Integer requiredQuantity,
        Integer ownedQuantity,
        Boolean sufficient,
        String sourceText
) {
}
