package com.xiuxian.game.profession.dto;

public record RecipeOutputResponse(
        String code,
        String name,
        String itemType,
        String rarity,
        Integer quantity,
        String description
) {
}
