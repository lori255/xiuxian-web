package com.xiuxian.game.profession.dto;

public record ProfessionResponse(
        String code,
        String name,
        String description,
        Integer level,
        Long exp,
        Boolean enabled,
        Boolean selected,
        Boolean selectable,
        String lockedReason,
        Integer maxLevel,
        Long currentLevelExp,
        Long nextLevelExp,
        Integer levelProgressPercent
) {
}
