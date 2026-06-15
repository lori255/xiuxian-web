-- 硬编码②（批1·战斗+掉落）：把写死的战斗胜率公式、试炼演练伤害基数、NPC 战斗掉落基数
-- 迁进 game_config，便于运营不发版调平衡。代码侧保留同值默认，保证未配置环境/单测行为不变。

INSERT INTO game_config (config_key, config_value, description, enabled) VALUES
    -- 胜率预估：winRate = clamp(base + round((玩家战力-敌战力)*coeff/max(1,敌战力)), min, max)
    ('battle.winrate.base_percent',   '50', '胜率预估基准(%)', 1),
    ('battle.winrate.power_coeff',    '45', '胜率预估战力差系数', 1),
    ('battle.winrate.min_percent',    '5',  '胜率预估下限(%)', 1),
    ('battle.winrate.max_percent',    '95', '胜率预估上限(%)', 1),
    -- 演练（非真实战斗）回合估算用的攻防基数加值
    ('battle.training.player_damage_base', '32', '演练估算玩家伤害基数加值', 1),
    ('battle.training.npc_damage_base',    '24', '演练估算 NPC 伤害基数加值', 1),
    -- NPC 战斗掉落基础奖励（按 (境界序号+1)*境界层数 线性放大）
    ('battle.npc_drop.base_exp_per_realm_level',          '80', 'NPC战斗基础修为(每境界层)', 1),
    ('battle.npc_drop.base_spirit_stone_per_realm_level', '20', 'NPC战斗基础灵石(每境界层)', 1)
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
