package com.xiuxian.game.player.dto;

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
        String passiveEffectJson,
        String upgradeCostJson,
        String passiveSummary,
        String nextLevelSummary,
        Integer level,
        boolean equipped,
        boolean learned,
        Long upgradeExpCost,
        Long upgradeSpiritStoneCost
) {
}
