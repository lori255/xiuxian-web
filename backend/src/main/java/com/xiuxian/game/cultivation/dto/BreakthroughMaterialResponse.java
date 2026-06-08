package com.xiuxian.game.cultivation.dto;

import java.util.List;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;

public record BreakthroughMaterialResponse(
        String code,
        String name,
        String itemType,
        String rarity,
        int requiredQuantity,
        int ownedQuantity,
        boolean sufficient,
        List<ItemCatalogSourceResponse> sources
) {
}
