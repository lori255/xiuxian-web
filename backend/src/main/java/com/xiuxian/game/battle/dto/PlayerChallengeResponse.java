package com.xiuxian.game.battle.dto;

import com.xiuxian.game.battle.model.BattleRoom;

public record PlayerChallengeResponse(
        String status,
        String challengeId,
        String challengerId,
        String challengerName,
        String defenderId,
        String defenderName,
        BattleRoom room,
        String message
) {
}
