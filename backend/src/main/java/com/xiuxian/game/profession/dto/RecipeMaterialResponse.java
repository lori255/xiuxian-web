package com.xiuxian.game.profession.dto;

import java.util.List;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;

public record RecipeMaterialResponse(
        String code,
        String name,
        String itemType,
        String rarity,
        Integer requiredQuantity,
        Integer ownedQuantity,
        Boolean sufficient,
        List<ItemCatalogSourceResponse> sources
) {
}
