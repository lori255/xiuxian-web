package com.xiuxian.game.tower.service;

import java.util.List;

public record TowerWeeklyRewardResponse(
        TowerProgressResponse progress,
        int auxiliaryGranted,
        int auxiliaryConverted,
        long spiritStone,
        List<String> messages
) {
}
