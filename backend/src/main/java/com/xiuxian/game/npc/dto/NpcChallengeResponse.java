package com.xiuxian.game.npc.dto;

public record NpcChallengeResponse(
        Long id,
        String code,
        String name,
        String npcType,
        String realm,
        Integer realmLevel,
        Integer maxHp,
        Integer maxMp,
        Integer attack,
        Integer defense,
        Integer powerScore,
        Integer playerPowerScore,
        Long regionId,
        String regionName,
        String regionMinRealm,
        Integer regionRiskLevel,
        String recommendationLevel,
        String recommendation,
        String profileText,
        String openingLine,
        String defeatLine,
        String victoryLine
) {
}
