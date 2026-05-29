package com.xiuxian.game.inventory.dto;

import java.util.List;

public record RewardSummary(
        long exp,
        long spiritStone,
        List<String> items,
        List<String> messages
) {
}
