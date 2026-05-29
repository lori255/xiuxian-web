package com.xiuxian.game.player.dto;

import java.time.LocalDateTime;

public record StatusEffectResponse(
        String code,
        String name,
        String type,
        Integer stackCount,
        Integer effectValue,
        LocalDateTime expiresAt
) {
}
