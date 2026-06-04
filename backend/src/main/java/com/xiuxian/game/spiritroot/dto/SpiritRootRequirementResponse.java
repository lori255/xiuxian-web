package com.xiuxian.game.spiritroot.dto;

public record SpiritRootRequirementResponse(
        String code,
        String name,
        String itemTemplateId,
        Integer required,
        Integer owned,
        Boolean sufficient,
        String sourceText
) {
}
