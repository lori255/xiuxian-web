package com.xiuxian.game.effect.model;

/**
 * 物品效果的结构化展示项：替代向前端透传 effect_json。
 * label 可直接渲染；effectType/statKey/targetCode/value 供前端做
 * 色调映射与装备属性对比等结构化用途。
 */
public record EffectPreviewItem(
        String effectType,
        String statKey,
        String targetCode,
        int value,
        boolean percent,
        String label
) {
}
