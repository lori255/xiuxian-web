package com.xiuxian.game.natal.service.dto;

/**
 * 单次锻造结果。success=是否升阶成功；pityTriggered=本次是否触发保底必成；
 * refundedMain/refundedStone=失败时返还的主材与灵石（仅 7 阶起且 fail_refund_half 为真时 > 0）。
 */
public record NatalForgeResultResponse(
        boolean success,
        boolean pityTriggered,
        int targetStage,
        int refundedMain,
        long refundedStone,
        String message,
        NatalArtifactStatusResponse status
) {
}
