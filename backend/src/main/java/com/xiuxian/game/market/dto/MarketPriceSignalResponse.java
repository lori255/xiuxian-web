package com.xiuxian.game.market.dto;

public record MarketPriceSignalResponse(
        Long itemTemplateId,
        String code,
        String name,
        String itemType,
        String rarity,
        Long estimateUnitPrice,
        Long minListingUnitPrice,
        Long maxBuyOrderUnitPrice,
        Long latestTradeUnitPrice,
        Long latestTradeTotalPrice,
        String latestTradeType,
        String latestTradeAt,
        Long listedQuantity,
        Long demandedQuantity,
        String signalText
) {
}
