package com.xiuxian.game.tower.service;

import java.util.List;

public record TowerChallengeResponse(
        boolean success,
        TowerProgressResponse progress,
        long spiritStone,
        List<String> messages
) {
}
