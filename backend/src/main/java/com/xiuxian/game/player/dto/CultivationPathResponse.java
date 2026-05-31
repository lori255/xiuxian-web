package com.xiuxian.game.player.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CultivationPathResponse(
        String pathCode,
        String pathName,
        String description,
        Integer level,
        Long exp,
        boolean selected,
        boolean selectable,
        String lockedReason,
        List<String> bonuses,
        List<String> explorationBonuses,
        List<String> recommendedSkillPaths,
        String nextNode,
        LocalDateTime selectedAt
) {
}
