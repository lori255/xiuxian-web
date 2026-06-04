package com.xiuxian.game.battle.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record BattleRoom(
        String roomId,
        Integer version,
        Long playerId,
        Long npcTemplateId,
        Long defenderPlayerId,
        Boolean pvp,
        Boolean defenderAuto,
        Long pendingPlayerSkillId,
        String pendingPlayerStance,
        Long pendingDefenderSkillId,
        String pendingDefenderStance,
        String sourceType,
        String sourceId,
        String sourceName,
        String status,
        Integer roundNumber,
        Instant turnDeadline,
        BattleFighter player,
        BattleFighter npc,
        List<BattleSupply> supplies,
        Map<String, Integer> playerCooldowns,
        Map<String, Integer> npcCooldowns,
        Long winnerId,
        BattleStats stats,
        BattleSummary summary,
        List<String> battleLog
) {
}
