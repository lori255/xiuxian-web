-- Phase 6 · 飞升纵切 Task2：飞升技能集 + skill_effect + 玉简配置键（仿渡劫 V145）。
-- ID：skill 29001-29010；skill_effect 5906_..。learn=渡劫×1.5。

INSERT INTO skill (id, code, name, type, path_type, element, target_scope, damage, mp_cost, cooldown, realm_required, learn_exp, learn_spirit_stone, upgrade_exp_base, upgrade_spirit_stone_base, enabled, availability_scope, description) VALUES
  (29001, 'AS_METAL_IMMORTAL_EDGE',   '飞升金诀',   'ATTACK',  'COMBAT',  'METAL',   'SINGLE_ENEMY', 348, 188, 3, 'ASCENSION', 18225, 4556, 5468, 1367, 1, 'SPECIFIC', '仙身合金，一斩超脱此界。'),
  (29002, 'AS_FIRE_IMMORTAL_BLAZE',   '飞升焚天',   'ATTACK',  'COMBAT',  'FIRE',    'SINGLE_ENEMY', 362, 195, 3, 'ASCENSION', 18225, 4556, 5468, 1367, 1, 'SPECIFIC', '仙火焚天灭世。'),
  (29003, 'AS_WATER_IMMORTAL_SURGE',  '飞升潮灭',   'ATTACK',  'COMBAT',  'WATER',   'SINGLE_ENEMY', 336, 181, 3, 'ASCENSION', 18225, 4556, 5468, 1367, 1, 'SPECIFIC', '仙潮层层灭杀。'),
  (29004, 'AS_THUNDER_IMMORTAL_CAGE', '飞升雷狱',   'CONTROL', 'COMBAT',  'THUNDER', 'SINGLE_ENEMY', 324, 203, 4, 'ASCENSION', 19136, 4784, 5741, 1435, 1, 'SPECIFIC', '仙雷雷狱定身锁神。'),
  (29005, 'AS_WOOD_IMMORTAL_BIND',    '飞升噬道',   'CONTROL', 'COMBAT',  'WOOD',    'SINGLE_ENEMY', 312, 199, 4, 'ASCENSION', 19136, 4784, 5741, 1435, 1, 'SPECIFIC', '生灭仙力缠经噬道。'),
  (29006, 'AS_EARTH_IMMORTAL_WARD',   '飞升仙域',   'DEFENSE', 'DEFENSE', 'EARTH',   'SINGLE_ALLY',    0, 155, 3, 'ASCENSION', 16403, 4101, 4921, 1230, 1, 'SPECIFIC', '仙身即仙域，化盾御敌。'),
  (29007, 'AS_WATER_IMMORTAL_MEND',   '飞升回元',   'SUPPORT', 'SUPPORT', 'WATER',   'SINGLE_ALLY',    0, 169, 3, 'ASCENSION', 17314, 4329, 5194, 1299, 1, 'SPECIFIC', '引仙力温养，疗愈同道。'),
  (29008, 'AS_WIND_IMMORTAL_STEP',    '飞升御风诀', 'PASSIVE', 'COMBAT',  'WIND',    'SINGLE_ENEMY',   0,   0, 0, 'ASCENSION', 20959, 5240, 6288, 1572, 1, 'SPECIFIC', '仙风常驻仙身，增益攻防。'),
  (29009, 'AS_ICE_IMMORTAL_LANCE',    '飞升寒锥',   'ATTACK',  'COMBAT',  'ICE',     'SINGLE_ENEMY', 343, 185, 3, 'ASCENSION', 18225, 4556, 5468, 1367, 1, 'SPECIFIC', '仙力凝寒成锥，洞穿元神。'),
  (29010, 'AS_MIXED_IMMORTAL_HARMONY','飞升归一诀', 'PASSIVE', 'COMBAT',  'MIXED',   'SINGLE_ENEMY',   0,   0, 0, 'ASCENSION', 20959, 5240, 6288, 1572, 1, 'SPECIFIC', '诸法飞升归一，增益气血灵力。')
ON DUPLICATE KEY UPDATE name=VALUES(name), type=VALUES(type), element=VALUES(element), target_scope=VALUES(target_scope), damage=VALUES(damage), mp_cost=VALUES(mp_cost), cooldown=VALUES(cooldown), realm_required=VALUES(realm_required), learn_exp=VALUES(learn_exp), learn_spirit_stone=VALUES(learn_spirit_stone), upgrade_exp_base=VALUES(upgrade_exp_base), upgrade_spirit_stone_base=VALUES(upgrade_spirit_stone_base), enabled=VALUES(enabled), description=VALUES(description);

INSERT INTO skill_effect (id, skill_id, scope, trigger_timing, target, effect_type, stat_key, base_value, value_per_level, percent_value, percent_per_level, duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled) VALUES
  (5906000000000000001, 29001, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      348, 31, 12, 0, 0, 0, 100, 1, 10, '飞升金诀主伤害', 1),
  (5906000000000000002, 29002, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      362, 32, 12, 0, 0, 0, 100, 1, 10, '飞升焚天主伤害', 1),
  (5906000000000000003, 29003, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      336, 30, 12, 0, 0, 0, 100, 1, 10, '飞升潮灭主伤害', 1),
  (5906000000000000004, 29004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      324, 29, 10, 0, 0, 0, 100, 1, 10, '飞升雷狱主伤害', 1),
  (5906000000000000005, 29004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'STUN',      0,  0,  0, 0, 1, 0, 100, 1, 20, '飞升雷狱眩晕', 1),
  (5906000000000000006, 29005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      312, 28, 10, 0, 0, 0, 100, 1, 10, '飞升噬道主伤害', 1),
  (5906000000000000007, 29005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'SILENCE',   0,  0,  0, 0, 1, 0, 100, 1, 20, '飞升噬道封灵', 1),
  (5906000000000000008, 29006, 'ACTIVE', 'ON_CAST','SELF',  'SHIELD',  NULL,      460, 44,  0, 0, 2, 0, 100, 1, 10, '飞升仙域护盾', 1),
  (5906000000000000009, 29007, 'ACTIVE', 'ON_CAST','SELF',  'HEAL',    NULL,      440, 42,  0, 0, 0, 0, 100, 1, 10, '飞升回元疗愈', 1),
  (5906000000000000010, 29008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','ATTACK', 19,  5,  0, 0, 0, 0, 100, 1, 30, '飞升御风诀增攻', 1),
  (5906000000000000011, 29008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','DEFENSE',16,  4,  0, 0, 0, 0, 100, 1, 40, '飞升御风诀增防', 1),
  (5906000000000000012, 29010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','HP',    190, 50,  0, 0, 0, 0, 100, 1, 30, '飞升归一诀增气血', 1),
  (5906000000000000013, 29010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','MP',    130, 40,  0, 0, 0, 0, 100, 1, 40, '飞升归一诀增灵力', 1)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), scope=VALUES(scope), trigger_timing=VALUES(trigger_timing), target=VALUES(target), effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), base_value=VALUES(base_value), value_per_level=VALUES(value_per_level), percent_value=VALUES(percent_value), duration_rounds=VALUES(duration_rounds), chance_percent=VALUES(chance_percent), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('skill.manual.sect_contribution_base.ASCENSION', '5600', '飞升功法玉简宗门贡献基数', 1),
  ('skill.manual.pool_chance_percent.ASCENSION', '1', '飞升功法玉简坊市出现概率(%)', 1),
  ('skill.manual.rarity_weight.ASCENSION', '1', '飞升功法玉简稀有度权重', 1),
  ('skill.manual.world_node_code.ASCENSION', 'AS_DAO_RUINS_NODE', '飞升功法玉简世界掉落节点', 1),
  ('skill.manual.world_drop_weight.ASCENSION', '1', '飞升功法玉简世界掉落权重', 1);
