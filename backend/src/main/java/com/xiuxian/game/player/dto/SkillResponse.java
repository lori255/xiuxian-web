package com.xiuxian.game.player.dto;

public record SkillResponse(
        Long id,
        String code,
        String name,
        String type,
        String element,
        Integer damage,
        Integer mpCost,
        Integer cooldown,
        String description,
        Integer level,
        boolean equipped
) {
}
