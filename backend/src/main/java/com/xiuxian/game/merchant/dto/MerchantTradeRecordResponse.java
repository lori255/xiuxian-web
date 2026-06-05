package com.xiuxian.game.merchant.dto;

public record MerchantTradeRecordResponse(
        String id,
        Long merchantId,
        String merchantName,
        Long itemTemplateId,
        String code,
        String name,
        String tradeType,
        int quantity,
        long unitPrice,
        long totalPrice,
        long estimateUnitPrice,
        String createdAt
) {
}
