-- Phase 5 · 渡劫纵切 Task2：渡劫技能集 + skill_effect + 玉简配置键（仿大乘 V141）。
-- ID：skill 28001-28010；skill_effect 5905_..。learn=大乘×1.5。

INSERT INTO skill (id, code, name, type, path_type, element, target_scope, damage, mp_cost, cooldown, realm_required, learn_exp, learn_spirit_stone, upgrade_exp_base, upgrade_spirit_stone_base, enabled, availability_scope, description) VALUES
  (28001, 'TR_METAL_TRIB_EDGE',   '渡劫金诀',   'ATTACK',  'COMBAT',  'METAL',   'SINGLE_ENEMY', 320, 174, 3, 'TRIBULATION', 12150, 3038, 3645, 911, 1, 'SPECIFIC', '劫身合金，一斩裂天劫。'),
  (28002, 'TR_FIRE_TRIB_BLAZE',   '渡劫焚天',   'ATTACK',  'COMBAT',  'FIRE',    'SINGLE_ENEMY', 333, 181, 3, 'TRIBULATION', 12150, 3038, 3645, 911, 1, 'SPECIFIC', '劫火焚天灭世。'),
  (28003, 'TR_WATER_TRIB_SURGE',  '渡劫潮灭',   'ATTACK',  'COMBAT',  'WATER',   'SINGLE_ENEMY', 309, 167, 3, 'TRIBULATION', 12150, 3038, 3645, 911, 1, 'SPECIFIC', '劫潮层层灭杀。'),
  (28004, 'TR_THUNDER_TRIB_CAGE', '渡劫雷狱',   'CONTROL', 'COMBAT',  'THUNDER', 'SINGLE_ENEMY', 298, 189, 4, 'TRIBULATION', 12758, 3189, 3828, 957, 1, 'SPECIFIC', '天劫雷狱定身锁神。'),
  (28005, 'TR_WOOD_TRIB_BIND',    '渡劫噬道',   'CONTROL', 'COMBAT',  'WOOD',    'SINGLE_ENEMY', 287, 185, 4, 'TRIBULATION', 12758, 3189, 3828, 957, 1, 'SPECIFIC', '生灭劫力缠经噬道。'),
  (28006, 'TR_EARTH_TRIB_WARD',   '渡劫劫域',   'DEFENSE', 'DEFENSE', 'EARTH',   'SINGLE_ALLY',    0, 143, 3, 'TRIBULATION', 10935, 2734, 3281, 820, 1, 'SPECIFIC', '劫身即劫域，化盾御敌。'),
  (28007, 'TR_WATER_TRIB_MEND',   '渡劫回元',   'SUPPORT', 'SUPPORT', 'WATER',   'SINGLE_ALLY',    0, 157, 3, 'TRIBULATION', 11543, 2886, 3463, 866, 1, 'SPECIFIC', '引劫力温养，疗愈同道。'),
  (28008, 'TR_WIND_TRIB_STEP',    '渡劫御风诀', 'PASSIVE', 'COMBAT',  'WIND',    'SINGLE_ENEMY',   0,   0, 0, 'TRIBULATION', 13973, 3493, 4192, 1048, 1, 'SPECIFIC', '劫风常驻劫身，增益攻防。'),
  (28009, 'TR_ICE_TRIB_LANCE',    '渡劫寒锥',   'ATTACK',  'COMBAT',  'ICE',     'SINGLE_ENEMY', 315, 171, 3, 'TRIBULATION', 12150, 3038, 3645, 911, 1, 'SPECIFIC', '劫力凝寒成锥，洞穿元神。'),
  (28010, 'TR_MIXED_TRIB_HARMONY','渡劫归一诀', 'PASSIVE', 'COMBAT',  'MIXED',   'SINGLE_ENEMY',   0,   0, 0, 'TRIBULATION', 13973, 3493, 4192, 1048, 1, 'SPECIFIC', '诸法渡劫归一，增益气血灵力。')
ON DUPLICATE KEY UPDATE name=VALUES(name), type=VALUES(type), element=VALUES(element), target_scope=VALUES(target_scope), damage=VALUES(damage), mp_cost=VALUES(mp_cost), cooldown=VALUES(cooldown), realm_required=VALUES(realm_required), learn_exp=VALUES(learn_exp), learn_spirit_stone=VALUES(learn_spirit_stone), upgrade_exp_base=VALUES(upgrade_exp_base), upgrade_spirit_stone_base=VALUES(upgrade_spirit_stone_base), enabled=VALUES(enabled), description=VALUES(description);

INSERT INTO skill_effect (id, skill_id, scope, trigger_timing, target, effect_type, stat_key, base_value, value_per_level, percent_value, percent_per_level, duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled) VALUES
  (5905000000000000001, 28001, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      320, 28, 12, 0, 0, 0, 100, 1, 10, '渡劫金诀主伤害', 1),
  (5905000000000000002, 28002, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      333, 30, 12, 0, 0, 0, 100, 1, 10, '渡劫焚天主伤害', 1),
  (5905000000000000003, 28003, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      309, 27, 12, 0, 0, 0, 100, 1, 10, '渡劫潮灭主伤害', 1),
  (5905000000000000004, 28004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      298, 26, 10, 0, 0, 0, 100, 1, 10, '渡劫雷狱主伤害', 1),
  (5905000000000000005, 28004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'STUN',      0,  0,  0, 0, 1, 0, 100, 1, 20, '渡劫雷狱眩晕', 1),
  (5905000000000000006, 28005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      287, 25, 10, 0, 0, 0, 100, 1, 10, '渡劫噬道主伤害', 1),
  (5905000000000000007, 28005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'SILENCE',   0,  0,  0, 0, 1, 0, 100, 1, 20, '渡劫噬道封灵', 1),
  (5905000000000000008, 28006, 'ACTIVE', 'ON_CAST','SELF',  'SHIELD',  NULL,      420, 40,  0, 0, 2, 0, 100, 1, 10, '渡劫劫域护盾', 1),
  (5905000000000000009, 28007, 'ACTIVE', 'ON_CAST','SELF',  'HEAL',    NULL,      400, 38,  0, 0, 0, 0, 100, 1, 10, '渡劫回元疗愈', 1),
  (5905000000000000010, 28008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','ATTACK', 17,  5,  0, 0, 0, 0, 100, 1, 30, '渡劫御风诀增攻', 1),
  (5905000000000000011, 28008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','DEFENSE',14,  4,  0, 0, 0, 0, 100, 1, 40, '渡劫御风诀增防', 1),
  (5905000000000000012, 28010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','HP',    170, 46,  0, 0, 0, 0, 100, 1, 30, '渡劫归一诀增气血', 1),
  (5905000000000000013, 28010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','MP',    116, 36,  0, 0, 0, 0, 100, 1, 40, '渡劫归一诀增灵力', 1)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), scope=VALUES(scope), trigger_timing=VALUES(trigger_timing), target=VALUES(target), effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), base_value=VALUES(base_value), value_per_level=VALUES(value_per_level), percent_value=VALUES(percent_value), duration_rounds=VALUES(duration_rounds), chance_percent=VALUES(chance_percent), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('skill.manual.sect_contribution_base.TRIBULATION', '4300', '渡劫功法玉简宗门贡献基数', 1),
  ('skill.manual.pool_chance_percent.TRIBULATION', '1', '渡劫功法玉简坊市出现概率(%)', 1),
  ('skill.manual.rarity_weight.TRIBULATION', '1', '渡劫功法玉简稀有度权重', 1),
  ('skill.manual.world_node_code.TRIBULATION', 'TR_DAO_RUINS_NODE', '渡劫功法玉简世界掉落节点', 1),
  ('skill.manual.world_drop_weight.TRIBULATION', '1', '渡劫功法玉简世界掉落权重', 1);
