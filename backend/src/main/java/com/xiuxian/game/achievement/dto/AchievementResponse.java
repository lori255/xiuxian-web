package com.xiuxian.game.achievement.dto;

import java.time.LocalDateTime;

public record AchievementResponse(
        String code,
        String name,
        String achievementType,
        int progress,
        int targetCount,
        boolean completed,
        String rewardJson,
        TitleResponse title,
        LocalDateTime completedAt
) {
}
