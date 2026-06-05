package com.xiuxian.game.merchant.dto;

public record MerchantSellableItemResponse(
        Long playerItemId,
        Long itemTemplateId,
        String code,
        String name,
        String itemType,
        String rarity,
        String realmRequired,
        String sourceText,
        String description,
        int quantity,
        long estimateUnitPrice,
        long sellPrice
) {
}
