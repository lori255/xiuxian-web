-- 后期内容大扩展 · 矩阵扩展系统（主路线图 §12.1/§5 DoD#1）：6 新境界各补
--   世界Boss(world_boss_template + reward_tier) / 秘境(secret_realm_template,difficulty_grade) / 突破成就(target_realm) / 称号(min_realm)。
-- 列结构以线上探针为准。世界Boss 复用各境界守关Boss npc(化神34007/炼虚35007/合体36007/大乘37007/渡劫38007/飞升39007)。
-- ID 段：world_boss 13401-13406；secret_realm 9401-9406；reward_rule 7542_..；reward_rule_item 7543_..；reward_tier 7552_..；
--        achievement 8201-8206；title 8094-8099。
-- target_realm/min_realm 目前为数据字段(无运行时消费方,Phase0补列)，此处按境界正确标注供前端/未来筛选；
-- 成就触发沿用既有 condition_json(BREAKTHROUGH actionType + targetRealm detail)运行时机制。

-- ============ 1) 世界Boss（每境界 1）============
INSERT INTO world_boss_template (id, code, name, realm, max_hp, attack, defense, duration_hours, attack_cooldown_seconds, npc_template_id, enabled) VALUES
  (13401, 'SF_DHARMA_WORLD_BOSS', '法天魔主·噬法巨阙', 'SOUL_FORMATION',  4800000,  90,  68, 72, 0, 34007, 1),
  (13402, 'VR_VOID_WORLD_BOSS',   '炼虚魔主·吞虚古魔', 'VOID_REFINEMENT', 7200000, 106,  81, 72, 0, 35007, 1),
  (13403, 'IN_LAW_WORLD_BOSS',    '合体魔主·崩世法魔', 'INTEGRATION',    10800000, 122,  94, 72, 0, 36007, 1),
  (13404, 'MA_SAINT_WORLD_BOSS',  '大乘魔主·灭世圣魔', 'MAHAYANA',       16200000, 138, 107, 72, 0, 37007, 1),
  (13405, 'TR_TRIB_WORLD_BOSS',   '渡劫魔主·焚天劫魔', 'TRIBULATION',    24300000, 154, 120, 72, 0, 38007, 1),
  (13406, 'AS_IMMORTAL_WORLD_BOSS','飞升魔主·堕仙天魔', 'ASCENSION',      36000000, 170, 133, 72, 0, 39007, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), realm=VALUES(realm), max_hp=VALUES(max_hp), attack=VALUES(attack), defense=VALUES(defense), npc_template_id=VALUES(npc_template_id), enabled=VALUES(enabled);

-- 世界Boss 贡献奖励：每Boss 2 档(PARTICIPATE/SLAYER)，各挂一条 reward_rule + reward_rule_item。
INSERT INTO reward_rule (id, owner_type, owner_code, name, reward_mode, priority, enabled) VALUES
  (7542000000000013401, 'WORLD_BOSS_TIER', 'SF_DHARMA_WORLD_BOSS:PARTICIPATE',  '法天魔主 参与奖励', 'GRANT_ALL', 1, 1),
  (7542000000000013402, 'WORLD_BOSS_TIER', 'SF_DHARMA_WORLD_BOSS:SLAYER',       '法天魔主 讨伐奖励', 'GRANT_ALL', 2, 1),
  (7542000000000013403, 'WORLD_BOSS_TIER', 'VR_VOID_WORLD_BOSS:PARTICIPATE',    '炼虚魔主 参与奖励', 'GRANT_ALL', 1, 1),
  (7542000000000013404, 'WORLD_BOSS_TIER', 'VR_VOID_WORLD_BOSS:SLAYER',         '炼虚魔主 讨伐奖励', 'GRANT_ALL', 2, 1),
  (7542000000000013405, 'WORLD_BOSS_TIER', 'IN_LAW_WORLD_BOSS:PARTICIPATE',     '合体魔主 参与奖励', 'GRANT_ALL', 1, 1),
  (7542000000000013406, 'WORLD_BOSS_TIER', 'IN_LAW_WORLD_BOSS:SLAYER',          '合体魔主 讨伐奖励', 'GRANT_ALL', 2, 1),
  (7542000000000013407, 'WORLD_BOSS_TIER', 'MA_SAINT_WORLD_BOSS:PARTICIPATE',   '大乘魔主 参与奖励', 'GRANT_ALL', 1, 1),
  (7542000000000013408, 'WORLD_BOSS_TIER', 'MA_SAINT_WORLD_BOSS:SLAYER',        '大乘魔主 讨伐奖励', 'GRANT_ALL', 2, 1),
  (7542000000000013409, 'WORLD_BOSS_TIER', 'TR_TRIB_WORLD_BOSS:PARTICIPATE',    '渡劫魔主 参与奖励', 'GRANT_ALL', 1, 1),
  (7542000000000013410, 'WORLD_BOSS_TIER', 'TR_TRIB_WORLD_BOSS:SLAYER',         '渡劫魔主 讨伐奖励', 'GRANT_ALL', 2, 1),
  (7542000000000013411, 'WORLD_BOSS_TIER', 'AS_IMMORTAL_WORLD_BOSS:PARTICIPATE','飞升魔主 参与奖励', 'GRANT_ALL', 1, 1),
  (7542000000000013412, 'WORLD_BOSS_TIER', 'AS_IMMORTAL_WORLD_BOSS:SLAYER',     '飞升魔主 讨伐奖励', 'GRANT_ALL', 2, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), reward_mode=VALUES(reward_mode), enabled=VALUES(enabled);

INSERT INTO reward_rule_item (id, reward_rule_id, target_type, target_code, quantity_min, quantity_max, priority, enabled) VALUES
  -- 化神 参与/讨伐
  (7543000000000013401, 7542000000000013401, 'STAT', 'EXP', 1200, 1200, 1, 1),
  (7543000000000013402, 7542000000000013401, 'CURRENCY', 'SPIRIT_STONE', 900, 900, 2, 1),
  (7543000000000013403, 7542000000000013402, 'STAT', 'EXP', 3600, 3600, 1, 1),
  (7543000000000013404, 7542000000000013402, 'ITEM', 'SF_DHARMA_FRAGMENT', 2, 4, 2, 1),
  -- 炼虚
  (7543000000000013405, 7542000000000013403, 'STAT', 'EXP', 2400, 2400, 1, 1),
  (7543000000000013406, 7542000000000013403, 'CURRENCY', 'SPIRIT_STONE', 1800, 1800, 2, 1),
  (7543000000000013407, 7542000000000013404, 'STAT', 'EXP', 7200, 7200, 1, 1),
  (7543000000000013408, 7542000000000013404, 'ITEM', 'VR_VOID_MARROW', 2, 4, 2, 1),
  -- 合体
  (7543000000000013409, 7542000000000013405, 'STAT', 'EXP', 4800, 4800, 1, 1),
  (7543000000000013410, 7542000000000013405, 'CURRENCY', 'SPIRIT_STONE', 3600, 3600, 2, 1),
  (7543000000000013411, 7542000000000013406, 'STAT', 'EXP', 14400, 14400, 1, 1),
  (7543000000000013412, 7542000000000013406, 'ITEM', 'IN_LAW_CRYSTAL', 2, 4, 2, 1),
  -- 大乘
  (7543000000000013413, 7542000000000013407, 'STAT', 'EXP', 9600, 9600, 1, 1),
  (7543000000000013414, 7542000000000013407, 'CURRENCY', 'SPIRIT_STONE', 7200, 7200, 2, 1),
  (7543000000000013415, 7542000000000013408, 'STAT', 'EXP', 28800, 28800, 1, 1),
  (7543000000000013416, 7542000000000013408, 'ITEM', 'MA_SAINT_CRYSTAL', 2, 4, 2, 1),
  -- 渡劫
  (7543000000000013417, 7542000000000013409, 'STAT', 'EXP', 19200, 19200, 1, 1),
  (7543000000000013418, 7542000000000013409, 'CURRENCY', 'SPIRIT_STONE', 14400, 14400, 2, 1),
  (7543000000000013419, 7542000000000013410, 'STAT', 'EXP', 57600, 57600, 1, 1),
  (7543000000000013420, 7542000000000013410, 'ITEM', 'TR_TRIB_CRYSTAL', 2, 4, 2, 1),
  -- 飞升
  (7543000000000013421, 7542000000000013411, 'STAT', 'EXP', 38400, 38400, 1, 1),
  (7543000000000013422, 7542000000000013411, 'CURRENCY', 'SPIRIT_STONE', 28800, 28800, 2, 1),
  (7543000000000013423, 7542000000000013412, 'STAT', 'EXP', 115200, 115200, 1, 1),
  (7543000000000013424, 7542000000000013412, 'ITEM', 'AS_IMMORTAL_CRYSTAL', 2, 4, 2, 1)
ON DUPLICATE KEY UPDATE target_type=VALUES(target_type), target_code=VALUES(target_code), quantity_min=VALUES(quantity_min), quantity_max=VALUES(quantity_max), enabled=VALUES(enabled);

INSERT INTO world_boss_reward_tier (id, boss_template_id, boss_code, tier_code, label, min_damage, min_percent, reward_rule_id, priority, enabled) VALUES
  (7552000000000013401, 13401, 'SF_DHARMA_WORLD_BOSS',  'PARTICIPATE', '参与', 1, 0.0, 7542000000000013401, 1, 1),
  (7552000000000013402, 13401, 'SF_DHARMA_WORLD_BOSS',  'SLAYER',      '讨伐', 1, 5.0, 7542000000000013402, 2, 1),
  (7552000000000013403, 13402, 'VR_VOID_WORLD_BOSS',    'PARTICIPATE', '参与', 1, 0.0, 7542000000000013403, 1, 1),
  (7552000000000013404, 13402, 'VR_VOID_WORLD_BOSS',    'SLAYER',      '讨伐', 1, 5.0, 7542000000000013404, 2, 1),
  (7552000000000013405, 13403, 'IN_LAW_WORLD_BOSS',     'PARTICIPATE', '参与', 1, 0.0, 7542000000000013405, 1, 1),
  (7552000000000013406, 13403, 'IN_LAW_WORLD_BOSS',     'SLAYER',      '讨伐', 1, 5.0, 7542000000000013406, 2, 1),
  (7552000000000013407, 13404, 'MA_SAINT_WORLD_BOSS',   'PARTICIPATE', '参与', 1, 0.0, 7542000000000013407, 1, 1),
  (7552000000000013408, 13404, 'MA_SAINT_WORLD_BOSS',   'SLAYER',      '讨伐', 1, 5.0, 7542000000000013408, 2, 1),
  (7552000000000013409, 13405, 'TR_TRIB_WORLD_BOSS',    'PARTICIPATE', '参与', 1, 0.0, 7542000000000013409, 1, 1),
  (7552000000000013410, 13405, 'TR_TRIB_WORLD_BOSS',    'SLAYER',      '讨伐', 1, 5.0, 7542000000000013410, 2, 1),
  (7552000000000013411, 13406, 'AS_IMMORTAL_WORLD_BOSS','PARTICIPATE', '参与', 1, 0.0, 7542000000000013411, 1, 1),
  (7552000000000013412, 13406, 'AS_IMMORTAL_WORLD_BOSS','SLAYER',      '讨伐', 1, 5.0, 7542000000000013412, 2, 1)
ON DUPLICATE KEY UPDATE boss_template_id=VALUES(boss_template_id), tier_code=VALUES(tier_code), label=VALUES(label), min_percent=VALUES(min_percent), reward_rule_id=VALUES(reward_rule_id), enabled=VALUES(enabled);

-- ============ 2) 秘境（每境界 1，difficulty_grade 分档）============
INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_rule_json, step_count, drop_table_json, default_npc_template_id, boss_npc_template_id, difficulty_grade, enabled) VALUES
  (9401, 'SF_DHARMA_REALM', '法纹证道秘境', 'SOUL_FORMATION', '{"terrain":"ruins","specialLocation":"RUINS"}', 3,
   '[{"step":1,"type":"GATHER","title":"法纹采撷","reward":{"exp":1200,"items":[{"code":"SF_SPIRIT_HERB","quantity":2}]}},{"step":2,"type":"EVENT","title":"法纹试炼","reward":{"exp":1600,"spiritStone":600}},{"step":3,"type":"BOSS","title":"法天主宰","reward":{"exp":3200,"items":[{"code":"SF_DHARMA_FRAGMENT","quantity":2}]}}]',
   34004, 34007, 'MID', 1),
  (9402, 'VR_VOID_REALM', '太虚证道秘境', 'VOID_REFINEMENT', '{"terrain":"ruins","specialLocation":"RUINS"}', 3,
   '[{"step":1,"type":"GATHER","title":"星墟采撷","reward":{"exp":2400,"items":[{"code":"VR_SPIRIT_GINSENG","quantity":2}]}},{"step":2,"type":"EVENT","title":"虚空试炼","reward":{"exp":3200,"spiritStone":1200}},{"step":3,"type":"BOSS","title":"太虚主宰","reward":{"exp":6400,"items":[{"code":"VR_VOID_MARROW","quantity":2}]}}]',
   35004, 35007, 'MID', 1),
  (9403, 'IN_LAW_REALM', '玄合证道秘境', 'INTEGRATION', '{"terrain":"ruins","specialLocation":"RUINS"}', 3,
   '[{"step":1,"type":"GATHER","title":"玄合采撷","reward":{"exp":4800,"items":[{"code":"IN_SPIRIT_LOTUS","quantity":2}]}},{"step":2,"type":"EVENT","title":"法则试炼","reward":{"exp":6400,"spiritStone":2400}},{"step":3,"type":"BOSS","title":"合道主宰","reward":{"exp":12800,"items":[{"code":"IN_LAW_CRYSTAL","quantity":2}]}}]',
   36004, 36007, 'HIGH', 1),
  (9404, 'MA_SAINT_REALM', '大乘证道秘境', 'MAHAYANA', '{"terrain":"ruins","specialLocation":"RUINS"}', 3,
   '[{"step":1,"type":"GATHER","title":"证道采撷","reward":{"exp":9600,"items":[{"code":"MA_SAINT_GRASS","quantity":2}]}},{"step":2,"type":"EVENT","title":"圣道试炼","reward":{"exp":12800,"spiritStone":4800}},{"step":3,"type":"BOSS","title":"证道主宰","reward":{"exp":25600,"items":[{"code":"MA_SAINT_CRYSTAL","quantity":2}]}}]',
   37004, 37007, 'HIGH', 1),
  (9405, 'TR_TRIB_REALM', '渡劫证道秘境', 'TRIBULATION', '{"terrain":"ruins","specialLocation":"RUINS"}', 3,
   '[{"step":1,"type":"GATHER","title":"劫雷采撷","reward":{"exp":19200,"items":[{"code":"TR_TRIB_GRASS","quantity":2}]}},{"step":2,"type":"EVENT","title":"天劫试炼","reward":{"exp":25600,"spiritStone":9600}},{"step":3,"type":"BOSS","title":"天劫主宰","reward":{"exp":51200,"items":[{"code":"TR_TRIB_CRYSTAL","quantity":2}]}}]',
   38004, 38007, 'HIGH', 1),
  (9406, 'AS_IMMORTAL_REALM', '飞升证道秘境', 'ASCENSION', '{"terrain":"ruins","specialLocation":"RUINS"}', 3,
   '[{"step":1,"type":"GATHER","title":"仙光采撷","reward":{"exp":38400,"items":[{"code":"AS_IMMORTAL_GRASS","quantity":2}]}},{"step":2,"type":"EVENT","title":"超脱试炼","reward":{"exp":51200,"spiritStone":19200}},{"step":3,"type":"BOSS","title":"飞升主宰","reward":{"exp":102400,"items":[{"code":"AS_IMMORTAL_CRYSTAL","quantity":2}]}}]',
   39004, 39007, 'HIGH', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), min_realm=VALUES(min_realm), entrance_rule_json=VALUES(entrance_rule_json), step_count=VALUES(step_count), drop_table_json=VALUES(drop_table_json), default_npc_template_id=VALUES(default_npc_template_id), boss_npc_template_id=VALUES(boss_npc_template_id), difficulty_grade=VALUES(difficulty_grade), enabled=VALUES(enabled);

-- ============ 3) 称号（每境界 1，min_realm 标注）============
INSERT INTO title_template (id, code, name, rarity, attr_json, min_realm, enabled) VALUES
  (8094, 'TITLE_SOUL_FORMATION', '化神道君', 'EPIC',      JSON_OBJECT('hp', 120, 'attack', 12),  'SOUL_FORMATION',  1),
  (8095, 'TITLE_VOID_REFINEMENT','炼虚道尊', 'EPIC',      JSON_OBJECT('hp', 160, 'attack', 16),  'VOID_REFINEMENT', 1),
  (8096, 'TITLE_INTEGRATION',    '合体道祖', 'LEGENDARY', JSON_OBJECT('hp', 220, 'attack', 22),  'INTEGRATION',     1),
  (8097, 'TITLE_MAHAYANA',       '大乘圣君', 'LEGENDARY', JSON_OBJECT('hp', 300, 'attack', 30),  'MAHAYANA',        1),
  (8098, 'TITLE_TRIBULATION',    '渡劫劫主', 'LEGENDARY', JSON_OBJECT('hp', 400, 'attack', 40),  'TRIBULATION',     1),
  (8099, 'TITLE_ASCENSION',      '飞升仙君', 'LEGENDARY', JSON_OBJECT('hp', 540, 'attack', 54),  'ASCENSION',       1)
ON DUPLICATE KEY UPDATE name=VALUES(name), rarity=VALUES(rarity), attr_json=VALUES(attr_json), min_realm=VALUES(min_realm), enabled=VALUES(enabled);

-- ============ 4) 突破成就（每境界 1，target_realm 标注，达成授予对应称号）============
-- condition 沿用既有 BREAKTHROUGH actionType 机制 + detail.targetRealm 限定目标境界。
INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, title_code, target_realm, enabled) VALUES
  (8201, 'ACH_REACH_SOUL_FORMATION',  '初窥法则·化神', 'BREAKTHROUGH', '{"actionType":"BREAKTHROUGH","targetCount":1,"detail":{"targetRealm":"SOUL_FORMATION"}}',  'TITLE_SOUL_FORMATION',  'SOUL_FORMATION',  1),
  (8202, 'ACH_REACH_VOID_REFINEMENT', '炼神返虚·炼虚', 'BREAKTHROUGH', '{"actionType":"BREAKTHROUGH","targetCount":1,"detail":{"targetRealm":"VOID_REFINEMENT"}}', 'TITLE_VOID_REFINEMENT', 'VOID_REFINEMENT', 1),
  (8203, 'ACH_REACH_INTEGRATION',     '法身合体·合体', 'BREAKTHROUGH', '{"actionType":"BREAKTHROUGH","targetCount":1,"detail":{"targetRealm":"INTEGRATION"}}',     'TITLE_INTEGRATION',     'INTEGRATION',     1),
  (8204, 'ACH_REACH_MAHAYANA',        '大乘圆满·大乘', 'BREAKTHROUGH', '{"actionType":"BREAKTHROUGH","targetCount":1,"detail":{"targetRealm":"MAHAYANA"}}',        'TITLE_MAHAYANA',        'MAHAYANA',        1),
  (8205, 'ACH_REACH_TRIBULATION',     '直面天劫·渡劫', 'BREAKTHROUGH', '{"actionType":"BREAKTHROUGH","targetCount":1,"detail":{"targetRealm":"TRIBULATION"}}',     'TITLE_TRIBULATION',     'TRIBULATION',     1),
  (8206, 'ACH_REACH_ASCENSION',       '白日飞升·飞升', 'BREAKTHROUGH', '{"actionType":"BREAKTHROUGH","targetCount":1,"detail":{"targetRealm":"ASCENSION"}}',       'TITLE_ASCENSION',       'ASCENSION',       1)
ON DUPLICATE KEY UPDATE name=VALUES(name), achievement_type=VALUES(achievement_type), condition_json=VALUES(condition_json), title_code=VALUES(title_code), target_realm=VALUES(target_realm), enabled=VALUES(enabled);
