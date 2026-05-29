package com.xiuxian.game.market.dto;

public record CreateMarketListingRequest(
        Long itemTemplateId,
        Integer quantity,
        Long unitPrice
) {
}
