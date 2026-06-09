package com.xiuxian.game.player.dto;

import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import java.util.List;

public record SkillResponse(
        Long id,
        String code,
        String name,
        String type,
        String pathType,
        String element,
        String realmRequired,
        Integer damage,
        Integer mpCost,
        Integer cooldown,
        String description,
        String upgradeCostJson,
        String passiveSummary,
        String nextLevelSummary,
        Integer level,
        boolean equipped,
        boolean learned,
        Long upgradeExpCost,
        Long upgradeSpiritStoneCost,
        String manualCode,
        String acquisitionSummary,
        List<ItemCatalogSourceResponse> acquisitionSources
) {
}
