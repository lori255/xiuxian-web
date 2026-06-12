package com.xiuxian.game.tower.service;

public record TowerProgressResponse(
        String weekKey,
        int highestFloor,
        int previousHighestFloor,
        boolean sweepUsed,
        boolean weeklyRewardClaimed
) {
}
