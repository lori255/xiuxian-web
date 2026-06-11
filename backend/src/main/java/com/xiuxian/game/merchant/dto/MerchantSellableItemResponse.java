package com.xiuxian.game.merchant.dto;

import java.util.List;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;

public record MerchantSellableItemResponse(
        Long playerItemId,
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
        int quantity,
        long estimateUnitPrice,
        long sellPrice
) {
}
