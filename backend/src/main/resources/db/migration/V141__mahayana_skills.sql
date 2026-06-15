-- Phase 4 · 大乘纵切 Task2：大乘技能集 + skill_effect + 玉简配置键（仿合体 V137）。
-- ID：skill 27001-27010；skill_effect 5904_..。learn=合体×1.5。

INSERT INTO skill (id, code, name, type, path_type, element, target_scope, damage, mp_cost, cooldown, realm_required, learn_exp, learn_spirit_stone, upgrade_exp_base, upgrade_spirit_stone_base, enabled, availability_scope, description) VALUES
  (27001, 'MA_METAL_SAINT_EDGE',   '大乘金诀',   'ATTACK',  'COMBAT',  'METAL',   'SINGLE_ENEMY', 293, 160, 3, 'MAHAYANA', 8100, 2025, 2430, 608, 1, 'SPECIFIC', '圣身合金，一斩证道之威。'),
  (27002, 'MA_FIRE_SAINT_BLAZE',   '大乘焚天',   'ATTACK',  'COMBAT',  'FIRE',    'SINGLE_ENEMY', 305, 167, 3, 'MAHAYANA', 8100, 2025, 2430, 608, 1, 'SPECIFIC', '证道之火焚天灭世。'),
  (27003, 'MA_WATER_SAINT_SURGE',  '大乘潮灭',   'ATTACK',  'COMBAT',  'WATER',   'SINGLE_ENEMY', 283, 153, 3, 'MAHAYANA', 8100, 2025, 2430, 608, 1, 'SPECIFIC', '证道之潮层层灭杀。'),
  (27004, 'MA_THUNDER_SAINT_CAGE', '大乘雷渊',   'CONTROL', 'COMBAT',  'THUNDER', 'SINGLE_ENEMY', 273, 174, 4, 'MAHAYANA', 8505, 2126, 2552, 638, 1, 'SPECIFIC', '证道雷渊定身锁神。'),
  (27005, 'MA_WOOD_SAINT_BIND',    '大乘噬道',   'CONTROL', 'COMBAT',  'WOOD',    'SINGLE_ENEMY', 263, 170, 4, 'MAHAYANA', 8505, 2126, 2552, 638, 1, 'SPECIFIC', '生灭证道缠经噬道。'),
  (27006, 'MA_EARTH_SAINT_WARD',   '大乘圣域',   'DEFENSE', 'DEFENSE', 'EARTH',   'SINGLE_ALLY',    0, 131, 3, 'MAHAYANA', 7290, 1823, 2187, 547, 1, 'SPECIFIC', '圣身即圣域，化盾御敌。'),
  (27007, 'MA_WATER_SAINT_MEND',   '大乘回元',   'SUPPORT', 'SUPPORT', 'WATER',   'SINGLE_ALLY',    0, 145, 3, 'MAHAYANA', 7695, 1924, 2309, 577, 1, 'SPECIFIC', '引证道之力温养，疗愈同道。'),
  (27008, 'MA_WIND_SAINT_STEP',    '大乘御风诀', 'PASSIVE', 'COMBAT',  'WIND',    'SINGLE_ENEMY',   0,   0, 0, 'MAHAYANA', 9315, 2329, 2795, 699, 1, 'SPECIFIC', '证道风行常驻圣身，增益攻防。'),
  (27009, 'MA_ICE_SAINT_LANCE',    '大乘寒锥',   'ATTACK',  'COMBAT',  'ICE',     'SINGLE_ENEMY', 288, 157, 3, 'MAHAYANA', 8100, 2025, 2430, 608, 1, 'SPECIFIC', '证道凝寒成锥，洞穿元神。'),
  (27010, 'MA_MIXED_SAINT_HARMONY','大乘归一诀', 'PASSIVE', 'COMBAT',  'MIXED',   'SINGLE_ENEMY',   0,   0, 0, 'MAHAYANA', 9315, 2329, 2795, 699, 1, 'SPECIFIC', '诸法证道归一，增益气血灵力。')
ON DUPLICATE KEY UPDATE name=VALUES(name), type=VALUES(type), element=VALUES(element), target_scope=VALUES(target_scope), damage=VALUES(damage), mp_cost=VALUES(mp_cost), cooldown=VALUES(cooldown), realm_required=VALUES(realm_required), learn_exp=VALUES(learn_exp), learn_spirit_stone=VALUES(learn_spirit_stone), upgrade_exp_base=VALUES(upgrade_exp_base), upgrade_spirit_stone_base=VALUES(upgrade_spirit_stone_base), enabled=VALUES(enabled), description=VALUES(description);

INSERT INTO skill_effect (id, skill_id, scope, trigger_timing, target, effect_type, stat_key, base_value, value_per_level, percent_value, percent_per_level, duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled) VALUES
  (5904000000000000001, 27001, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      293, 26, 12, 0, 0, 0, 100, 1, 10, '大乘金诀主伤害', 1),
  (5904000000000000002, 27002, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      305, 27, 12, 0, 0, 0, 100, 1, 10, '大乘焚天主伤害', 1),
  (5904000000000000003, 27003, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      283, 25, 12, 0, 0, 0, 100, 1, 10, '大乘潮灭主伤害', 1),
  (5904000000000000004, 27004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      273, 24, 10, 0, 0, 0, 100, 1, 10, '大乘雷渊主伤害', 1),
  (5904000000000000005, 27004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'STUN',      0,  0,  0, 0, 1, 0, 100, 1, 20, '大乘雷渊眩晕', 1),
  (5904000000000000006, 27005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      263, 23, 10, 0, 0, 0, 100, 1, 10, '大乘噬道主伤害', 1),
  (5904000000000000007, 27005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'SILENCE',   0,  0,  0, 0, 1, 0, 100, 1, 20, '大乘噬道封灵', 1),
  (5904000000000000008, 27006, 'ACTIVE', 'ON_CAST','SELF',  'SHIELD',  NULL,      380, 36,  0, 0, 2, 0, 100, 1, 10, '大乘圣域护盾', 1),
  (5904000000000000009, 27007, 'ACTIVE', 'ON_CAST','SELF',  'HEAL',    NULL,      360, 34,  0, 0, 0, 0, 100, 1, 10, '大乘回元疗愈', 1),
  (5904000000000000010, 27008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','ATTACK', 15,  4,  0, 0, 0, 0, 100, 1, 30, '大乘御风诀增攻', 1),
  (5904000000000000011, 27008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','DEFENSE',12,  3,  0, 0, 0, 0, 100, 1, 40, '大乘御风诀增防', 1),
  (5904000000000000012, 27010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','HP',    150, 42,  0, 0, 0, 0, 100, 1, 30, '大乘归一诀增气血', 1),
  (5904000000000000013, 27010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','MP',    102, 32,  0, 0, 0, 0, 100, 1, 40, '大乘归一诀增灵力', 1)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), scope=VALUES(scope), trigger_timing=VALUES(trigger_timing), target=VALUES(target), effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), base_value=VALUES(base_value), value_per_level=VALUES(value_per_level), percent_value=VALUES(percent_value), duration_rounds=VALUES(duration_rounds), chance_percent=VALUES(chance_percent), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('skill.manual.sect_contribution_base.MAHAYANA', '3300', '大乘功法玉简宗门贡献基数', 1),
  ('skill.manual.pool_chance_percent.MAHAYANA', '1', '大乘功法玉简坊市出现概率(%)', 1),
  ('skill.manual.rarity_weight.MAHAYANA', '1', '大乘功法玉简稀有度权重', 1),
  ('skill.manual.world_node_code.MAHAYANA', 'MA_DAO_RUINS_NODE', '大乘功法玉简世界掉落节点', 1),
  ('skill.manual.world_drop_weight.MAHAYANA', '1', '大乘功法玉简世界掉落权重', 1);
