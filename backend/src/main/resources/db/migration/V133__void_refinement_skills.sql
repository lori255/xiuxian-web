-- Phase 2 · 炼虚纵切 Task2：炼虚技能集 + skill_effect + 玉简配置键（仿化神 V128）。
-- ID：skill 25001-25010；skill_effect 5902_..。learn=化神档×1.5。玉简生态启动自动生成。

INSERT INTO skill (id, code, name, type, path_type, element, target_scope, damage, mp_cost, cooldown, realm_required, learn_exp, learn_spirit_stone, upgrade_exp_base, upgrade_spirit_stone_base, enabled, availability_scope, description) VALUES
  (25001, 'VR_METAL_VOID_EDGE',   '太虚金锋',   'ATTACK',  'COMBAT',  'METAL',   'SINGLE_ENEMY', 240, 132, 3, 'VOID_REFINEMENT', 3600, 900, 1080, 270, 1, 'SPECIFIC', '炼虚神识返虚为锋，斩开法则。'),
  (25002, 'VR_FIRE_STAR_BLAZE',   '周天星焰',   'ATTACK',  'COMBAT',  'FIRE',    'SINGLE_ENEMY', 250, 138, 3, 'VOID_REFINEMENT', 3600, 900, 1080, 270, 1, 'SPECIFIC', '引周天星火焚敌，绵延不绝。'),
  (25003, 'VR_WATER_VOID_SURGE',  '太虚潮涌',   'ATTACK',  'COMBAT',  'WATER',   'SINGLE_ENEMY', 232, 126, 3, 'VOID_REFINEMENT', 3600, 900, 1080, 270, 1, 'SPECIFIC', '虚空之潮层层涌动，冲垮道基。'),
  (25004, 'VR_THUNDER_VOID_CAGE', '太虚雷狱',   'CONTROL', 'COMBAT',  'THUNDER', 'SINGLE_ENEMY', 224, 144, 4, 'VOID_REFINEMENT', 3780, 945, 1134, 284, 1, 'SPECIFIC', '返虚雷法织狱，定身锁神。'),
  (25005, 'VR_WOOD_VOID_BIND',    '太虚噬灵',   'CONTROL', 'COMBAT',  'WOOD',    'SINGLE_ENEMY', 216, 140, 4, 'VOID_REFINEMENT', 3780, 945, 1134, 284, 1, 'SPECIFIC', '生灭法则缠经噬灵，封其神通。'),
  (25006, 'VR_EARTH_VOID_WARD',   '太虚法域',   'DEFENSE', 'DEFENSE', 'EARTH',   'SINGLE_ALLY',    0, 108, 3, 'VOID_REFINEMENT', 3240, 810, 972, 243, 1, 'SPECIFIC', '展开太虚法域护身，化盾御敌。'),
  (25007, 'VR_WATER_STAR_MEND',   '周天回元',   'SUPPORT', 'SUPPORT', 'WATER',   'SINGLE_ALLY',    0, 120, 3, 'VOID_REFINEMENT', 3420, 855, 1026, 257, 1, 'SPECIFIC', '引周天星力温养，疗愈同道。'),
  (25008, 'VR_WIND_VOID_STEP',    '返虚御风诀', 'PASSIVE', 'COMBAT',  'WIND',    'SINGLE_ENEMY',   0,   0, 0, 'VOID_REFINEMENT', 4140, 1035, 1242, 311, 1, 'SPECIFIC', '返虚风法常驻法身，增益攻防。'),
  (25009, 'VR_ICE_VOID_LANCE',    '太虚寒锥',   'ATTACK',  'COMBAT',  'ICE',     'SINGLE_ENEMY', 236, 130, 3, 'VOID_REFINEMENT', 3600, 900, 1080, 270, 1, 'SPECIFIC', '神识凝太虚寒气成锥，洞穿元神。'),
  (25010, 'VR_MIXED_VOID_HARMONY','返虚归元诀', 'PASSIVE', 'COMBAT',  'MIXED',   'SINGLE_ENEMY',   0,   0, 0, 'VOID_REFINEMENT', 4140, 1035, 1242, 311, 1, 'SPECIFIC', '调和诸法返归太虚，增益气血灵力。')
ON DUPLICATE KEY UPDATE name=VALUES(name), type=VALUES(type), element=VALUES(element), target_scope=VALUES(target_scope), damage=VALUES(damage), mp_cost=VALUES(mp_cost), cooldown=VALUES(cooldown), realm_required=VALUES(realm_required), learn_exp=VALUES(learn_exp), learn_spirit_stone=VALUES(learn_spirit_stone), upgrade_exp_base=VALUES(upgrade_exp_base), upgrade_spirit_stone_base=VALUES(upgrade_spirit_stone_base), enabled=VALUES(enabled), description=VALUES(description);

INSERT INTO skill_effect (id, skill_id, scope, trigger_timing, target, effect_type, stat_key, base_value, value_per_level, percent_value, percent_per_level, duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled) VALUES
  (5902000000000000001, 25001, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      240, 22, 12, 0, 0, 0, 100, 1, 10, '太虚金锋主伤害', 1),
  (5902000000000000002, 25002, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      250, 23, 12, 0, 0, 0, 100, 1, 10, '周天星焰主伤害', 1),
  (5902000000000000003, 25003, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      232, 21, 12, 0, 0, 0, 100, 1, 10, '太虚潮涌主伤害', 1),
  (5902000000000000004, 25004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      224, 20, 10, 0, 0, 0, 100, 1, 10, '太虚雷狱主伤害', 1),
  (5902000000000000005, 25004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'STUN',      0,  0,  0, 0, 1, 0, 100, 1, 20, '太虚雷狱眩晕', 1),
  (5902000000000000006, 25005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      216, 19, 10, 0, 0, 0, 100, 1, 10, '太虚噬灵主伤害', 1),
  (5902000000000000007, 25005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'SILENCE',   0,  0,  0, 0, 1, 0, 100, 1, 20, '太虚噬灵封灵', 1),
  (5902000000000000008, 25006, 'ACTIVE', 'ON_CAST','SELF',  'SHIELD',  NULL,      300, 28,  0, 0, 2, 0, 100, 1, 10, '太虚法域护盾', 1),
  (5902000000000000009, 25007, 'ACTIVE', 'ON_CAST','SELF',  'HEAL',    NULL,      280, 26,  0, 0, 0, 0, 100, 1, 10, '周天回元疗愈', 1),
  (5902000000000000010, 25008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','ATTACK', 11,  3,  0, 0, 0, 0, 100, 1, 30, '返虚御风诀增攻', 1),
  (5902000000000000011, 25008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','DEFENSE', 8,  2,  0, 0, 0, 0, 100, 1, 40, '返虚御风诀增防', 1),
  (5902000000000000012, 25010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','HP',    110, 34,  0, 0, 0, 0, 100, 1, 30, '返虚归元诀增气血', 1),
  (5902000000000000013, 25010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','MP',     74, 24,  0, 0, 0, 0, 100, 1, 40, '返虚归元诀增灵力', 1)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), scope=VALUES(scope), trigger_timing=VALUES(trigger_timing), target=VALUES(target), effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), base_value=VALUES(base_value), value_per_level=VALUES(value_per_level), percent_value=VALUES(percent_value), duration_rounds=VALUES(duration_rounds), chance_percent=VALUES(chance_percent), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('skill.manual.sect_contribution_base.VOID_REFINEMENT', '1900', '炼虚功法玉简宗门贡献基数', 1),
  ('skill.manual.pool_chance_percent.VOID_REFINEMENT', '2', '炼虚功法玉简坊市出现概率(%)', 1),
  ('skill.manual.rarity_weight.VOID_REFINEMENT', '1', '炼虚功法玉简稀有度权重', 1),
  ('skill.manual.world_node_code.VOID_REFINEMENT', 'VR_VOID_RUINS_NODE', '炼虚功法玉简世界掉落节点', 1),
  ('skill.manual.world_drop_weight.VOID_REFINEMENT', '1', '炼虚功法玉简世界掉落权重', 1);
