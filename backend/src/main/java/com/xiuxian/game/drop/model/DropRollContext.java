package com.xiuxian.game.drop.model;

import com.xiuxian.game.drop.random.DropRandomSource;

public record DropRollContext(
        Long playerId,
        String playerRealm,
        String dropChannel,
        DropRandomSource randomSource
) {
    public static DropRollContext empty() {
        return new DropRollContext(null, null, null, null);
    }

    public DropRollContext withDropChannel(String dropChannel) {
        return new DropRollContext(playerId, playerRealm, dropChannel, randomSource);
    }
}
