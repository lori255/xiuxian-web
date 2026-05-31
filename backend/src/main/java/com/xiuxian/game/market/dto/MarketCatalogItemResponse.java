package com.xiuxian.game.market.dto;

public record MarketCatalogItemResponse(
        Long itemTemplateId,
        String code,
        String name,
        String itemType,
        String rarity,
        String realmRequired,
        String sourceText,
        String description,
        Long estimateUnitPrice,
        Long maxUnitPrice
) {
}
