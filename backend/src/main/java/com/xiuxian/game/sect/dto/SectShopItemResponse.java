package com.xiuxian.game.sect.dto;

import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import java.util.List;

public record SectShopItemResponse(
        Long id,
        Long itemTemplateId,
        String code,
        String name,
        String itemType,
        String rarity,
        String realmRequired,
        List<ItemCatalogSourceResponse> sources,
        String description,
        java.util.List<com.xiuxian.game.effect.model.EffectPreviewItem> effectPreview,
        Integer pillToxinPerUse,
        Integer sectLevelRequired,
        Long costContribution,
        Integer weeklyLimit,
        Integer purchasedThisWeek,
        Integer remainingThisWeek,
        boolean available,
        String unavailableReason
) {
}
