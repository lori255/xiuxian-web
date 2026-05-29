package com.xiuxian.game.market.dto;

public record MarketEventResponse(
        String type,
        MarketListingResponse listing
) {
}
