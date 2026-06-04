package com.xiuxian.game.player.dto;

import java.util.List;

public record PlayerProfileResponse(
        Long id,
        String username,
        String role,
        String nickname,
        String spiritRoot,
        SpiritRootEffectResponse spiritRootEffect,
        String realm,
        Integer realmLevel,
        Long exp,
        Long nextBreakthroughExp,
        Integer hp,
        Integer maxHp,
        Integer mp,
        Integer maxMp,
        Integer attack,
        Integer defense,
        Integer powerScore,
        Long spiritStone,
        Long currentRegionId,
        String cultivationStatus,
        String cultivationStartedAt,
        List<SkillResponse> skills,
        List<StatusEffectResponse> statusEffects,
        List<EquipmentResponse> equipment
) {
}
