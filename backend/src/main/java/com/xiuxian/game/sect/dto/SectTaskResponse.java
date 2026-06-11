package com.xiuxian.game.sect.dto;

import com.xiuxian.game.reward.model.RulePreviewItem;
import java.util.List;

public record SectTaskResponse(
        String code,
        String name,
        String taskType,
        List<RulePreviewItem> costPreview,
        List<RulePreviewItem> rewardPreview,
        Integer contribution,
        boolean completedToday
) {
}
