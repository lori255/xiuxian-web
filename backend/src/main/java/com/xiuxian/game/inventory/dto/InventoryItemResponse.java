package com.xiuxian.game.inventory.dto;

public record InventoryItemResponse(
        Long itemId,
        Long templateId,
        String code,
        String name,
        String itemType,
        String rarity,
        String realmRequired,
        String sourceText,
        String description,
        String effectJson,
        Integer quantity
) {
}
