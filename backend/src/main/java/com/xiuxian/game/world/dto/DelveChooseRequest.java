package com.xiuxian.game.world.dto;

/** 探幽复杂事件决策请求。 */
public record DelveChooseRequest(
        Integer expectedDepth,
        String choiceCode
) {
}
