package com.xiuxian.game.reward.model;

/**
 * 规则预览项：reward_rule_item / cost_rule_item 的展示形态，
 * label 为可直接渲染的文本（如 "修为 +260"、"灵石 -20"、"凝气散 x1"）。
 */
public record RulePreviewItem(
        String targetType,
        String targetCode,
        String name,
        int quantity,
        String label
) {
}
