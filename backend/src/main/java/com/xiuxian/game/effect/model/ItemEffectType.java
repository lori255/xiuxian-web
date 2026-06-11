package com.xiuxian.game.effect.model;

/**
 * 物品效果类型（effect_rule_item.effect_type 的执行子集 + 展示专用类型）。
 * EQUIPMENT_SLOT / STAT_BONUS 由装备链路单独消费；BATTLE_SUPPLY 仅展示
 * （战斗补给执行由 BattleService 按 game_config 的符箓 code 判定）。
 */
public enum ItemEffectType {
    HEAL_HP,
    RESTORE_MP,
    ADD_EXP,
    CLEAR_PILL_TOXIN,
    REDUCE_PILL_TOXIN,
    UNLOCK_SKILL,
    BATTLE_SUPPLY
}
