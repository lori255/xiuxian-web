package com.xiuxian.game.facility.dto;

import java.time.LocalDateTime;
import java.util.List;

public record FacilityResponse(
        String code,
        String name,
        String facilityType,
        int level,
        int maxLevel,
        int slotCount,
        boolean unlocked,
        String upgradeCostJson,
        String effectJson,
        String description,
        List<String> unlockedTaskCodes,
        LocalDateTime unlockedAt
) {
}
