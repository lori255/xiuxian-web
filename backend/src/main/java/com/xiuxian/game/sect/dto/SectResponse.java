package com.xiuxian.game.sect.dto;

public record SectResponse(
        String id,
        String name,
        Integer level,
        Long fund,
        String notice,
        String ownerPlayerId,
        long memberCount,
        boolean joined,
        Integer maxLevel,
        Long nextLevelCost,
        Boolean canUpgrade,
        String upgradeUnavailableReason
) {
}
