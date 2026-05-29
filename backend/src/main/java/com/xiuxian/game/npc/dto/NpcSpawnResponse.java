package com.xiuxian.game.npc.dto;

public record NpcSpawnResponse(
        Long spawnId,
        Long templateId,
        String npcName,
        String npcType,
        String realm,
        Integer realmLevel,
        Long regionId,
        Integer aliveCount,
        Integer maxCount,
        Integer respawnSeconds
) {
}
