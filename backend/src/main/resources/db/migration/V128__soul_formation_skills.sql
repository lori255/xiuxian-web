-- 后期内容大扩展 Phase 1 · 化神纵切 Task2：化神技能集（元素×类型矩阵）+ skill_effect + 玉简配置键。
-- 玉简 item + 四类来源(掉落/宗门商店/坊市/世界节点)由 SkillManualProvisioningService 启动时自动生成(读 skill.manual.*.<realm>)。
-- 列以线上为准：skill 无 passive_effect_json/upgrade_cost_json，效果全走 skill_effect。
-- ID 段：skill 24001-24010；skill_effect 5901_0000_0000_0000_0xx。learn 成本=元婴档×~1.6，type 系数沿用。

INSERT INTO skill (id, code, name, type, path_type, element, target_scope, damage, mp_cost, cooldown, realm_required, learn_exp, learn_spirit_stone, upgrade_exp_base, upgrade_spirit_stone_base, enabled, availability_scope, description) VALUES
  (24001, 'SF_METAL_DHARMA_BLADE', '法纹金锋',   'ATTACK',  'COMBAT',  'METAL',   'SINGLE_ENEMY', 215, 120, 3, 'SOUL_FORMATION', 2400, 600, 720, 180, 1, 'SPECIFIC', '化神神识驭法纹成锋，金气贯穿法身。'),
  (24002, 'SF_FIRE_LAW_PILLAR',    '焚天法柱',   'ATTACK',  'COMBAT',  'FIRE',    'SINGLE_ENEMY', 225, 126, 3, 'SOUL_FORMATION', 2400, 600, 720, 180, 1, 'SPECIFIC', '引动天火法则，化柱焚敌。'),
  (24003, 'SF_WATER_VOID_TIDE',    '虚渊潮汐',   'ATTACK',  'COMBAT',  'WATER',   'SINGLE_ENEMY', 208, 114, 3, 'SOUL_FORMATION', 2400, 600, 720, 180, 1, 'SPECIFIC', '神识牵引虚空之潮，连绵冲刷。'),
  (24004, 'SF_THUNDER_LAW_CAGE',   '诛仙雷牢',   'CONTROL', 'COMBAT',  'THUNDER', 'SINGLE_ENEMY', 200, 132, 4, 'SOUL_FORMATION', 2520, 630, 756, 189, 1, 'SPECIFIC', '雷法则织牢，定身夺势。'),
  (24005, 'SF_WOOD_LAW_BIND',      '万木噤声',   'CONTROL', 'COMBAT',  'WOOD',    'SINGLE_ENEMY', 192, 128, 4, 'SOUL_FORMATION', 2520, 630, 756, 189, 1, 'SPECIFIC', '生机法则缠缚经脉，封其灵窍。'),
  (24006, 'SF_EARTH_DHARMA_WARD',  '法天厚壁',   'DEFENSE', 'DEFENSE', 'EARTH',   'SINGLE_ALLY',    0,  96, 3, 'SOUL_FORMATION', 2160, 540, 648, 162, 1, 'SPECIFIC', '凝厚土法则护住法身，化盾御敌。'),
  (24007, 'SF_WATER_SPIRIT_MEND',  '神识回春',   'SUPPORT', 'SUPPORT', 'WATER',   'SINGLE_ALLY',    0, 108, 3, 'SOUL_FORMATION', 2280, 570, 684, 171, 1, 'SPECIFIC', '以神识温养气血，疗愈同道。'),
  (24008, 'SF_WIND_LAW_STEP',      '御风法身诀', 'PASSIVE', 'COMBAT',  'WIND',    'SINGLE_ENEMY',   0,   0, 0, 'SOUL_FORMATION', 2760, 690, 828, 207, 1, 'SPECIFIC', '风法则常驻法身，提升攻防。'),
  (24009, 'SF_ICE_SOUL_LANCE',     '寒识冰锥',   'ATTACK',  'COMBAT',  'ICE',     'SINGLE_ENEMY', 212, 118, 3, 'SOUL_FORMATION', 2400, 600, 720, 180, 1, 'SPECIFIC', '神识凝寒成锥，贯穿元神。'),
  (24010, 'SF_MIXED_LAW_HARMONY',  '法则归一诀', 'PASSIVE', 'COMBAT',  'MIXED',   'SINGLE_ENEMY',   0,   0, 0, 'SOUL_FORMATION', 2760, 690, 828, 207, 1, 'SPECIFIC', '调和诸般法则常驻法身，增益气血灵力。')
ON DUPLICATE KEY UPDATE name=VALUES(name), type=VALUES(type), element=VALUES(element), target_scope=VALUES(target_scope), damage=VALUES(damage), mp_cost=VALUES(mp_cost), cooldown=VALUES(cooldown), realm_required=VALUES(realm_required), learn_exp=VALUES(learn_exp), learn_spirit_stone=VALUES(learn_spirit_stone), upgrade_exp_base=VALUES(upgrade_exp_base), upgrade_spirit_stone_base=VALUES(upgrade_spirit_stone_base), enabled=VALUES(enabled), description=VALUES(description);

-- skill_effect：ATTACK→DAMAGE；CONTROL→DAMAGE+CONTROL(STUN/SILENCE)；DEFENSE→SHIELD；SUPPORT→HEAL；PASSIVE→STAT_BONUS。
INSERT INTO skill_effect (id, skill_id, scope, trigger_timing, target, effect_type, stat_key, base_value, value_per_level, percent_value, percent_per_level, duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled) VALUES
  (5901000000000000001, 24001, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      215, 20, 12, 0, 0, 0, 100, 1, 10, '法纹金锋主伤害', 1),
  (5901000000000000002, 24002, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      225, 21, 12, 0, 0, 0, 100, 1, 10, '焚天法柱主伤害', 1),
  (5901000000000000003, 24003, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      208, 19, 12, 0, 0, 0, 100, 1, 10, '虚渊潮汐主伤害', 1),
  (5901000000000000004, 24004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      200, 18, 10, 0, 0, 0, 100, 1, 10, '诛仙雷牢主伤害', 1),
  (5901000000000000005, 24004, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'STUN',      0,  0,  0, 0, 1, 0, 100, 1, 20, '诛仙雷牢眩晕', 1),
  (5901000000000000006, 24005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'DAMAGE',  NULL,      192, 17, 10, 0, 0, 0, 100, 1, 10, '万木噤声主伤害', 1),
  (5901000000000000007, 24005, 'ACTIVE', 'ON_HIT', 'ENEMY', 'CONTROL', 'SILENCE',   0,  0,  0, 0, 1, 0, 100, 1, 20, '万木噤声封灵', 1),
  (5901000000000000008, 24006, 'ACTIVE', 'ON_CAST','SELF',  'SHIELD',  NULL,      260, 24,  0, 0, 2, 0, 100, 1, 10, '法天厚壁护盾', 1),
  (5901000000000000009, 24007, 'ACTIVE', 'ON_CAST','SELF',  'HEAL',    NULL,      240, 22,  0, 0, 0, 0, 100, 1, 10, '神识回春疗愈', 1),
  (5901000000000000010, 24008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','ATTACK',  9,  3,  0, 0, 0, 0, 100, 1, 30, '御风法身诀增攻', 1),
  (5901000000000000011, 24008, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','DEFENSE', 6,  2,  0, 0, 0, 0, 100, 1, 40, '御风法身诀增防', 1),
  (5901000000000000012, 24010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','HP',     90, 30,  0, 0, 0, 0, 100, 1, 30, '法则归一诀增气血', 1),
  (5901000000000000013, 24010, 'PASSIVE','ON_EQUIP','SELF', 'STAT_BONUS','MP',     60, 20,  0, 0, 0, 0, 100, 1, 40, '法则归一诀增灵力', 1)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), scope=VALUES(scope), trigger_timing=VALUES(trigger_timing), target=VALUES(target), effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), base_value=VALUES(base_value), value_per_level=VALUES(value_per_level), percent_value=VALUES(percent_value), duration_rounds=VALUES(duration_rounds), chance_percent=VALUES(chance_percent), priority=VALUES(priority), enabled=VALUES(enabled);

-- 玉简按境界参数（SkillManualProvisioningService 读，自动生成玉简+四类来源）。延元婴档梯度（更贵更稀）。
INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('skill.manual.sect_contribution_base.SOUL_FORMATION', '1400', '化神功法玉简宗门贡献基数', 1),
  ('skill.manual.pool_chance_percent.SOUL_FORMATION', '2', '化神功法玉简坊市出现概率(%)', 1),
  ('skill.manual.rarity_weight.SOUL_FORMATION', '1', '化神功法玉简稀有度权重', 1),
  ('skill.manual.world_node_code.SOUL_FORMATION', 'SF_ASCENT_RUINS_NODE', '化神功法玉简世界掉落节点', 1),
  ('skill.manual.world_drop_weight.SOUL_FORMATION', '1', '化神功法玉简世界掉落权重', 1);
