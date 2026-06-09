package com.xiuxian.game.market.dto;

import java.util.List;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;

public record MarketCatalogItemResponse(
        Long itemTemplateId,
        String code,
        String name,
        String itemType,
        String rarity,
        String realmRequired,
        List<ItemCatalogSourceResponse> sources,
        String description,
        String effectJson,
        Integer pillToxinPerUse,
        Long estimateUnitPrice,
        Long maxUnitPrice
) {
}
