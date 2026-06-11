package com.xiuxian.game.reward.model;

import java.util.List;

public record RewardGrantCommand(
        Long playerId,
        String sourceType,
        String sourceId,
        String reason,
        List<RewardGrantTargetCommand> targets
) {
    public RewardGrantCommand {
        targets = targets == null ? List.of() : List.copyOf(targets);
    }
}
