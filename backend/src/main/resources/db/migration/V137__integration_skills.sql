-- Phase 3 · 合体纵切 Task2：合体技能集 + skill_effect + 玉简配置键（仿炼虚 V133）。
-- ID：skill 26001-26010；skill_effect 5903_..。learn=炼虚×1.5。

INSERT INTO skill (id, code, name, type, path_type, element, target_scope, damage, mp_cost, cooldown, realm_required, learn_exp, learn_spirit_stone, upgrade_exp_base, upgrade_spirit_stone_base, enabled, availability_scope, description) VALUES
  (26001, 'IN_METAL_LAW_EDGE',   '玄合金诀',   'ATTACK',  'COMBAT',  'METAL',   'SINGLE_ENEMY', 266, 146, 3, 'INTEGRATION', 5400, 1350, 1620, 405, 1, 'SPECIFIC', '法身合金，一斩裂法则。'),
  (26002, 'IN_FIRE_LAW_BLAZE',   '合道焚世',   'ATTACK',  'COMBAT',  'FIRE',    'SINGLE_ENEMY', 277, 152, 3, 'INTEGRATION', 5400, 1350, 1620, 405, 1, 'SPECIFIC', '法则化火，焚世燎原。'),
  (26003, 'IN_WATER_LAW_SURGE',  '玄合潮灭',   'ATTACK',  'COMBAT',  'WATER',   'SINGLE_ENEMY', 257, 139, 3, 'INTEGRATION', 5400, 1350, 1620, 405, 1, 'SPECIFIC', '法则之潮层层灭杀。'),
  (26004, 'IN_THUNDER_LAW_CAGE', '合道雷渊',   'CONTROL', 'COMBAT',  'THUNDER', 'SINGLE_ENEMY', 248, 158, 4, 'INTEGRATION', 5670, 1418, 1701, 425, 1, 'SPECIFIC', '法则雷渊定身锁神。'),
  (26005, 'IN_WOOD_LAW_BIND',    '玄合噬道',   'CONTROL', 'COMBAT',  'WOOD',    'SINGLE_ENEMY', 239, 154, 4, 'INTEGRATION', 5670, 1418, 1701, 425, 1, 'SPECIFIC', '生灭法则缠经噬道。'),
  (26006, 'IN_EARTH_LAW_WARD',   '合体法域',   'DEFENSE', 'DEFENSE', 'EARTH',   'SINGLE_ALLY',    0, 119, 3, 'INTEGRATION', 4860, 1215, 1458, 365, 1, 'SPECIFIC', '法身即法域，化盾御敌。'),
  (26007, 'IN_WATER_LAW_MEND',   '合道回元',   'SUPPORT', 'SUPPORT', 'WATER',   'SINGLE_ALLY',    0, 132, 3, 'INTEGRATION', 5130, 1283, 1539, 385, 1, 'SPECIFIC', '引法则之力温养，疗愈同道。'),
  (26008, 'IN_WIND_LAW_STEP',    '合道御风诀', 'PASSIVE', 'COMBAT',  'WIND',    'SINGLE_ENEMY',   0,   0, 0, 'INTEGRATION', 6210, 1553, 1863, 466, 1, 'SPECIFIC', '法则风行常驻法身，增益攻防。'),
  (26009, 'IN_ICE_LAW_LANCE',    '玄合寒锥',   'ATTACK',  'COMBAT',  'ICE',     'SINGLE_ENEMY', 261, 143, 3, 'INTEGRATION', 5400, 1350, 1620, 405, 1, 'SPECIFIC', '法则凝寒成锥，洞穿元神。'),
  (26010, 'IN_MIXED_LAW_HARMONY','合道归一诀', 'PASSIVE', 'COMBAT',  'MIXED',   'SINGLE_ENEMY',   0,   0, 0, 'INTEGRATION', 6210, 1553, 1863, 466, 1, 'SPECIFIC', '诸法合道归一，增益气血灵力。')
ON DUPLICATE KEY UPDATE name=VALUES(name), type=VALUES(type), element=VALUES(element), target_scope=VALUES(target_scope), damage=VALUES(damage), mp_cost=VALUES(mp_cost), cooldown=VALUES(cooldown), realm_required=VALUES(realm_required), learn_exp=VALUES(learn_exp), learn_spirit_stone=VALUES(learn_spirit_stone), upgrade_exp_base=VALUES(upgrade_exp_base), upgrade_spirit_stone_base=VALUES(upgrade_spirit_stone_base), enabled=VALUES(enabled), description=VALUES(description);

INSERT INTO skill_effect (id, skill_id, scope, trigger_timing, target, effect_type, stat_key, base_value, value_per_level, percent_value, percent_per_level, duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled) VALUES
  (5903000000000000001, 26001, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      266, 24, 12, 0, 0, 0, 100, 1, 10, '玄合金诀主伤害', 1),
  (5903000000000000002, 26002, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      277, 25, 12, 0, 0, 0, 100, 1, 10, '合道焚世主伤害', 1),
  (5903000000000000003, 26003, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      257, 23, 12, 0, 0, 0, 100, 1, 10, '玄合潮灭主伤害', 1),
  (5903000000000000004, 26004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      248, 22, 10, 0, 0, 0, 100, 1, 10, '合道雷渊主伤害', 1),
  (5903000000000000005, 26004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'STUN',      0,  0,  0, 0, 1, 0, 100, 1, 20, '合道雷渊眩晕', 1),
  (5903000000000000006, 26005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      239, 21, 10, 0, 0, 0, 100, 1, 10, '玄合噬道主伤害', 1),
  (5903000000000000007, 26005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'SILENCE',   0,  0,  0, 0, 1, 0, 100, 1, 20, '玄合噬道封灵', 1),
  (5903000000000000008, 26006, 'ACTIVE', 'ON_CAST','SELF',  'SHIELD',  NULL,      340, 32,  0, 0, 2, 0, 100, 1, 10, '合体法域护盾', 1),
  (5903000000000000009, 26007, 'ACTIVE', 'ON_CAST','SELF',  'HEAL',    NULL,      320, 30,  0, 0, 0, 0, 100, 1, 10, '合道回元疗愈', 1),
  (5903000000000000010, 26008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','ATTACK', 13,  4,  0, 0, 0, 0, 100, 1, 30, '合道御风诀增攻', 1),
  (5903000000000000011, 26008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','DEFENSE',10,  3,  0, 0, 0, 0, 100, 1, 40, '合道御风诀增防', 1),
  (5903000000000000012, 26010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','HP',    130, 38,  0, 0, 0, 0, 100, 1, 30, '合道归一诀增气血', 1),
  (5903000000000000013, 26010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','MP',     88, 28,  0, 0, 0, 0, 100, 1, 40, '合道归一诀增灵力', 1)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), scope=VALUES(scope), trigger_timing=VALUES(trigger_timing), target=VALUES(target), effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), base_value=VALUES(base_value), value_per_level=VALUES(value_per_level), percent_value=VALUES(percent_value), duration_rounds=VALUES(duration_rounds), chance_percent=VALUES(chance_percent), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('skill.manual.sect_contribution_base.INTEGRATION', '2500', '合体功法玉简宗门贡献基数', 1),
  ('skill.manual.pool_chance_percent.INTEGRATION', '2', '合体功法玉简坊市出现概率(%)', 1),
  ('skill.manual.rarity_weight.INTEGRATION', '1', '合体功法玉简稀有度权重', 1),
  ('skill.manual.world_node_code.INTEGRATION', 'IN_DAO_RUINS_NODE', '合体功法玉简世界掉落节点', 1),
  ('skill.manual.world_drop_weight.INTEGRATION', '1', '合体功法玉简世界掉落权重', 1);
