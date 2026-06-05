package com.xiuxian.game.merchant.dto;

public record MerchantBuyRequest(
        Long offerId,
        Integer quantity
) {
}
