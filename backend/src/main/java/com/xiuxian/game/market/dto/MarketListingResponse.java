package com.xiuxian.game.market.dto;

public record MarketListingResponse(
        String id,
        Long sellerPlayerId,
        String sellerName,
        Long buyerPlayerId,
        Long itemTemplateId,
        String code,
        String name,
        String itemType,
        String rarity,
        Integer quantity,
        Long unitPrice,
        Long totalPrice,
        Long estimateUnitPrice,
        Long maxUnitPrice,
        Integer taxRatePercent,
        Long taxAmount,
        String status,
        String listedAt,
        String soldAt,
        String canceledAt
) {
}
