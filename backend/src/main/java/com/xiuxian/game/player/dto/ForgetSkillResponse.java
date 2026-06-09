package com.xiuxian.game.player.dto;

public record ForgetSkillResponse(
        Long skillId,
        String skillCode,
        String skillName,
        long refundedExp,
        long refundedSpiritStone,
        PlayerProfileResponse profile
) {
}
