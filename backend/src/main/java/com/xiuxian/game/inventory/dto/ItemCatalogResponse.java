package com.xiuxian.game.inventory.dto;

import java.util.List;

public record ItemCatalogResponse(
        Long templateId,
        String code,
        String name,
        String itemType,
        String rarity,
        String realmRequired,
        String description,
        String effectJson,
        Integer pillToxinPerUse,
        List<ItemCatalogSourceResponse> sources
) {
}
