package com.xiuxian.game.inventory.dto;

public record ItemCatalogResponse(
        Long templateId,
        String code,
        String name,
        String itemType,
        String rarity,
        String realmRequired,
        String sourceText,
        String description,
        String effectJson
) {
}
