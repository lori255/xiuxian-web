package com.xiuxian.game.spiritroot.dto;

import com.xiuxian.game.player.dto.SpiritRootEffectResponse;
import java.time.LocalDateTime;
import java.util.List;

public record SpiritRootOptionResponse(
        String targetRoot,
        String targetName,
        SpiritRootEffectResponse effect,
        String minRealm,
        Integer minRealmLevel,
        Long spiritStoneCost,
        Integer cooldownHours,
        LocalDateTime cooldownReadyAt,
        Boolean realmSufficient,
        Boolean cooldownReady,
        Boolean canChange,
        String disabledReason,
        List<SpiritRootRequirementResponse> requirements
) {
}
