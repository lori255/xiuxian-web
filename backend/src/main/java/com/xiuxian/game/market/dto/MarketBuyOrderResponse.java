package com.xiuxian.game.market.dto;

public record MarketBuyOrderResponse(
        String id,
        Long buyerPlayerId,
        String buyerName,
        Long sellerPlayerId,
        String sellerName,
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
        Long escrowAmount,
        String status,
        String intentType,
        String intentText,
        String createdAt,
        String filledAt,
        String canceledAt
) {
}
