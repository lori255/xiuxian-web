package com.xiuxian.game.player.dto;

public record EquipmentResponse(
        String id,
        String slot,
        Long itemTemplateId,
        String code,
        String name,
        String rarity,
        String realmRequired,
        Integer level,
        Integer durability,
        Integer maxDurability,
        Integer hpBonus,
        Integer mpBonus,
        Integer attackBonus,
        Integer defenseBonus,
        Long upgradeSpiritStoneCost,
        String description,
        String affixJson,
        java.util.List<com.xiuxian.game.effect.model.EffectPreviewItem> effectPreview
) {
}
