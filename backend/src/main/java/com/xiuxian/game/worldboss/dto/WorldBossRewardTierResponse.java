package com.xiuxian.game.worldboss.dto;

import com.xiuxian.game.reward.model.RulePreviewItem;
import java.util.List;

public record WorldBossRewardTierResponse(
        String code,
        String label,
        long minDamage,
        double minPercent,
        List<RulePreviewItem> rewardPreview,
        boolean eligible
) {
}
