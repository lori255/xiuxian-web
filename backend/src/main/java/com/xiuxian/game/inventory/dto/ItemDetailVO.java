package com.xiuxian.game.inventory.dto;

import java.util.List;

public record ItemDetailVO(
        Long id,
        String code,
        String name,
        String type,
        String typeName,
        String rarity,
        String rarityName,
        String realmRequired,
        String realmName,
        String description,
        String effectText,
        String spiritRootRequired,
        List<ItemSourceVO> sources,
        List<ItemUsageVO> usages
) {
}
