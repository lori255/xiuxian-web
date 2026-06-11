package com.xiuxian.game.drop.model;

import java.util.List;

public record DropRollResult(
        String ownerType,
        Long ownerId,
        String ownerCode,
        List<DropRollItemResult> rewards
) {
    public DropRollResult {
        rewards = rewards == null ? List.of() : List.copyOf(rewards);
    }

    public boolean empty() {
        return rewards.isEmpty();
    }

    public static DropRollResult empty(String ownerType, Long ownerId) {
        return new DropRollResult(ownerType, ownerId, null, List.of());
    }
}
