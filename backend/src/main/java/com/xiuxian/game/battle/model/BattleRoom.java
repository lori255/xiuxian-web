package com.xiuxian.game.battle.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record BattleRoom(
        String roomId,
        Integer version,
        Long playerId,
        Long npcTemplateId,
        String status,
        Integer roundNumber,
        Instant turnDeadline,
        BattleFighter player,
        BattleFighter npc,
        Map<String, Integer> playerCooldowns,
        Map<String, Integer> npcCooldowns,
        Long winnerId,
        BattleSummary summary,
        List<String> battleLog
) {
}
