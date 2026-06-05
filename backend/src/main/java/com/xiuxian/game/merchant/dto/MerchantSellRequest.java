package com.xiuxian.game.merchant.dto;

public record MerchantSellRequest(
        Long itemTemplateId,
        Integer quantity
) {
}
