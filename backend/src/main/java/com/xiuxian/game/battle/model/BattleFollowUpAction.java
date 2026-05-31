package com.xiuxian.game.battle.model;

public record BattleFollowUpAction(
        String actionType,
        String label,
        String description,
        String routeTarget,
        String sourceType
) {
}
