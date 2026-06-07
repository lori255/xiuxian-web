package com.xiuxian.game.meta.dto;

/**
 * 下发给前端的玩法调参，前端据此做血/蓝条平滑预判等展示，
 * 数值与后端权威结算保持一致，全部来源于 game_config。
 */
public record ClientConfigResponse(
        double naturalHpRecoveryRatioPerHour,
        double naturalMpRecoveryRatioPerHour
) {
}
