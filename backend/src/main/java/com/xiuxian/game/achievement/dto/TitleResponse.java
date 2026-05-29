package com.xiuxian.game.achievement.dto;

import java.time.LocalDateTime;

public record TitleResponse(
        String code,
        String name,
        String rarity,
        String attrJson,
        String sourceText,
        boolean acquired,
        boolean equipped,
        LocalDateTime acquiredAt
) {
}
