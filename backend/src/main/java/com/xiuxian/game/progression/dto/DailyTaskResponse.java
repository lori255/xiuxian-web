package com.xiuxian.game.progression.dto;

import com.xiuxian.game.reward.model.RulePreviewItem;
import java.util.List;

public record DailyTaskResponse(
        String code,
        String name,
        String taskType,
        Integer progress,
        Integer targetCount,
        Boolean completed,
        Boolean claimed,
        List<RulePreviewItem> rewardPreview,
        String recommendationTitle,
        String routeTarget,
        String shortDesc
) {
}
