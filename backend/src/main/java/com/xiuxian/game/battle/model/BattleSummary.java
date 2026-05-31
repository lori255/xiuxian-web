package com.xiuxian.game.battle.model;

import java.util.List;

public record BattleSummary(
        Integer totalDamageDealt,
        Integer totalDamageTaken,
        Integer totalHealing,
        Integer totalMpCost,
        Integer keyRound,
        List<String> narrative,
        List<BattleFollowUpAction> followUpActions
) {
}
