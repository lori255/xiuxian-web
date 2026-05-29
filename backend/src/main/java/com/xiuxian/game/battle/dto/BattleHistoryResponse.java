package com.xiuxian.game.battle.dto;

import java.time.LocalDateTime;

public record BattleHistoryResponse(
        Long id,
        String battleType,
        Long defenderNpcTemplateId,
        Long winnerId,
        String result,
        String battleLogJson,
        LocalDateTime createdAt
) {
}
