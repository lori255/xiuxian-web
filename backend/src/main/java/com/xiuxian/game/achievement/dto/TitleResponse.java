package com.xiuxian.game.achievement.dto;

import java.util.List;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;

import java.time.LocalDateTime;

public record TitleResponse(
        String code,
        String name,
        String rarity,
        String attrJson,
        List<ItemCatalogSourceResponse> sources,
        boolean acquired,
        boolean equipped,
        LocalDateTime acquiredAt
) {
}
