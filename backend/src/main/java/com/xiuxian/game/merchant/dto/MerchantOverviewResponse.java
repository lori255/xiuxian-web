package com.xiuxian.game.merchant.dto;

import java.util.List;

public record MerchantOverviewResponse(
        MerchantResponse merchant,
        List<MerchantOfferResponse> normalOffers,
        List<MerchantOfferResponse> dailySpecialOffers,
        List<MerchantSellableItemResponse> sellableItems
) {
}
