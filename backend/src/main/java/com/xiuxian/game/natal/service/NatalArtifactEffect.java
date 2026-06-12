package com.xiuxian.game.natal.service;

/**
 * 本命法宝对玩家最终属性的聚合贡献。
 * 固定值（flat）与称号/路线同模式并入 EquipmentEffect 通道；
 * 百分比（percent）与灵根百分比同通道相加。
 * 法宝休眠（dormant）时全部为 0。
 */
public record NatalArtifactEffect(
        int hpBonus,
        int mpBonus,
        int attackBonus,
        int defenseBonus,
        int hpPercent,
        int mpPercent,
        int attackPercent,
        int defensePercent
) {
    public static NatalArtifactEffect empty() {
        return new NatalArtifactEffect(0, 0, 0, 0, 0, 0, 0, 0);
    }

    public boolean isEmpty() {
        return hpBonus == 0 && mpBonus == 0 && attackBonus == 0 && defenseBonus == 0
                && hpPercent == 0 && mpPercent == 0 && attackPercent == 0 && defensePercent == 0;
    }
}
