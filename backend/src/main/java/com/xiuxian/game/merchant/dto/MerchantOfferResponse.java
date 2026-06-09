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
        String effectJson,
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
