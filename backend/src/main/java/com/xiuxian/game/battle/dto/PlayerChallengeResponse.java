package com.xiuxian.game.battle.dto;

import com.xiuxian.game.battle.model.BattleRoom;

public record PlayerChallengeResponse(
        String status,
        String challengeId,
        Long challengerId,
        String challengerName,
        Long defenderId,
        String defenderName,
        BattleRoom room,
        String message
) {
}
