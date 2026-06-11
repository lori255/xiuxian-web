package com.xiuxian.game.codex.service;

import com.xiuxian.game.inventory.dto.ItemSourceVO;
import java.util.List;

public record CodexItemEntryVO(
        Long codexEntryId,
        Long itemId,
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
        Integer pillToxinPerUse,
        Boolean unlocked,
        List<ItemSourceVO> sourcesPreview,
        Integer sortOrder
) {
}
