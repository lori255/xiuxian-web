package com.xiuxian.game.material.service;

import java.util.List;

public record MaterialCapResult(
        String weekKey,
        int grantedCount,
        int convertedCount,
        long spiritStone,
        List<String> messages
) {
}
