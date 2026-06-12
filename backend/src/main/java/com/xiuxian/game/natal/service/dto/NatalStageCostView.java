package com.xiuxian.game.natal.service.dto;

/**
 * 下一阶锻造的消耗与成功率预览。effectiveSuccessPercent 已计入保底（保底时为 100）。
 * ownedMain/ownedAux/ownedSpiritStone 供前端展示材料缺口并联动坊市求购。
 */
public record NatalStageCostView(
        int targetStage,
        int effectiveSuccessPercent,
        int baseSuccessPercent,
        int mainMaterialCount,
        int auxMaterialCount,
        int spiritStoneCost,
        boolean failRefundHalf,
        boolean pityReady,
        boolean pathLevelAllows,
        int ownedMain,
        int ownedAux,
        long ownedSpiritStone
) {
}
