package com.xiuxian.game.merchant.dto;

import java.util.List;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;

public record MerchantOfferResponse(
        String offerId,
        Long merchantId,
        String merchantName,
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
        String offerType,
        long estimateUnitPrice,
        long buyPrice,
        long sellPrice,
        int stockLimit,
        int remainingStock,
        int rarityWeight,
        String refreshDate
) {
}
