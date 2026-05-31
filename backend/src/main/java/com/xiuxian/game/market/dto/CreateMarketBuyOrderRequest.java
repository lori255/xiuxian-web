package com.xiuxian.game.market.dto;

public record CreateMarketBuyOrderRequest(
        Long itemTemplateId,
        Integer quantity,
        Long unitPrice,
        String intentType,
        String intentText
) {
}
