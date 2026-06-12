package com.xiuxian.game.tower.service;

import java.util.List;

public record TowerStatusResponse(
        TowerProgressResponse progress,
        int nextFloor,
        int sweepTargetFloor,
        int weeklyAuxiliaryEstimate,
        List<TowerModifierResponse> modifiers
) {
}
