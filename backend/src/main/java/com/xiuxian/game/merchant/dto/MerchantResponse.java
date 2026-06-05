package com.xiuxian.game.merchant.dto;

public record MerchantResponse(
        Long id,
        String code,
        String name,
        String description,
        int buyMarkupPercent,
        int sellDiscountPercent,
        int dailySpecialCount
) {
}
