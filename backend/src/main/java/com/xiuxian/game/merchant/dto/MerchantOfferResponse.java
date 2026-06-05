package com.xiuxian.game.merchant.dto;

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
        String sourceText,
        String description,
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
