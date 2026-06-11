package com.xiuxian.game.inventory.dto;

import java.util.List;

public record InventoryItemResponse(
        Long itemId,
        Long templateId,
        String code,
        String name,
        String itemType,
        String rarity,
        String realmRequired,
        List<ItemCatalogSourceResponse> sources,
        String description,
        java.util.List<com.xiuxian.game.effect.model.EffectPreviewItem> effectPreview,
        Integer pillToxinPerUse,
        Integer quantity
) {
}
