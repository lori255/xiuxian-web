package com.xiuxian.game.battle.event;

public record SecretRealmBattleFinishedEvent(
        Long playerId,
        String sourceId,
        String roomId,
        boolean victory
) {
}
