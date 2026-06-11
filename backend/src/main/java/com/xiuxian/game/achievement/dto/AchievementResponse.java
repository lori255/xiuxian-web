package com.xiuxian.game.achievement.dto;

import com.xiuxian.game.reward.model.RulePreviewItem;
import java.time.LocalDateTime;
import java.util.List;

public record AchievementResponse(
        String code,
        String name,
        String achievementType,
        int progress,
        int targetCount,
        boolean completed,
        List<RulePreviewItem> rewardPreview,
        TitleResponse title,
        LocalDateTime completedAt
) {
}
