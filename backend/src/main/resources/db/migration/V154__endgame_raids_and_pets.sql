-- 后期内容大扩展 · 矩阵补全（主路线图 §12.1：组队周本 raid + 灵宠 pet 每境界都补）。
-- 每境界 1 周本(raid_template min_realm + 3 阶段 SMALL_BOSS×2+FINAL_BOSS 复用本境界怪 + 掉落池本境界材料/装备)
--   + 1 灵宠(pet_template realm_required + 本境界技能池 + 捕获源=本境界秘境Boss)。
-- 复用既有 raid/pet 结构。ID 段：raid 1000002-1000007；stage 1000301-1000320；loot 1000301-1000314；pet 1010011-1010016。
-- 周本怪复用各境界守关/精英/Boss npc：化神34005/34006/34007、炼虚35005/6/7、合体36005/6/7、大乘37005/6/7、渡劫38005/6/7、飞升39005/6/7。

-- ============ 1) 周本（raid_template）============
INSERT INTO raid_template (id, code, name, min_realm, boss_element, description, enabled) VALUES
  (1000002, 'SF_DHARMA_RAID',   '法纹道场·三人周本', 'SOUL_FORMATION',  'METAL',   '化神修士组队挑战的法纹道场，三阶段攻坚，需 MAIN/BREAK/GUARD 分工，每周 3 次。', 1),
  (1000003, 'VR_VOID_RAID',     '太虚秘阵·三人周本', 'VOID_REFINEMENT', 'WATER',   '炼虚修士组队挑战的太虚秘阵，三阶段攻坚。', 1),
  (1000004, 'IN_LAW_RAID',      '玄合法殿·三人周本', 'INTEGRATION',     'EARTH',   '合体修士组队挑战的玄合法殿，三阶段攻坚。', 1),
  (1000005, 'MA_SAINT_RAID',    '证道圣坛·三人周本', 'MAHAYANA',        'FIRE',    '大乘修士组队挑战的证道圣坛，三阶段攻坚。', 1),
  (1000006, 'TR_TRIB_RAID',     '天劫战场·三人周本', 'TRIBULATION',     'THUNDER', '渡劫修士组队挑战的天劫战场，三阶段攻坚。', 1),
  (1000007, 'AS_IMMORTAL_RAID', '登仙道场·三人周本', 'ASCENSION',       'METAL',   '飞升修士组队挑战的登仙道场，三阶段攻坚，当世最高难度。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), min_realm=VALUES(min_realm), boss_element=VALUES(boss_element), description=VALUES(description), enabled=VALUES(enabled);

-- ============ 2) 周本阶段（每本 3 阶段：精英→守关→终Boss，复用本境界怪 npc）============
INSERT INTO raid_stage_template (id, raid_code, stage_index, stage_type, name, npc_group_json, mechanism_json, boss_hp, enabled) VALUES
  -- 化神
  (1000301, 'SF_DHARMA_RAID', 1, 'SMALL_BOSS', '意念收割者', '[{"templateId":34005,"statPercent":140}]', NULL, 6000, 1),
  (1000302, 'SF_DHARMA_RAID', 2, 'SMALL_BOSS', '登仙守关者', '[{"templateId":34006,"statPercent":140}]', NULL, 7500, 1),
  (1000303, 'SF_DHARMA_RAID', 3, 'FINAL_BOSS', '法天主宰',   '[{"templateId":34007,"statPercent":160}]', NULL, 12000, 1),
  -- 炼虚
  (1000304, 'VR_VOID_RAID', 1, 'SMALL_BOSS', '噬念虚灵',   '[{"templateId":35005,"statPercent":140}]', NULL, 9000, 1),
  (1000305, 'VR_VOID_RAID', 2, 'SMALL_BOSS', '返虚守关者', '[{"templateId":35006,"statPercent":140}]', NULL, 11000, 1),
  (1000306, 'VR_VOID_RAID', 3, 'FINAL_BOSS', '太虚主宰',   '[{"templateId":35007,"statPercent":160}]', NULL, 18000, 1),
  -- 合体
  (1000307, 'IN_LAW_RAID', 1, 'SMALL_BOSS', '噬道玄灵',   '[{"templateId":36005,"statPercent":140}]', NULL, 13000, 1),
  (1000308, 'IN_LAW_RAID', 2, 'SMALL_BOSS', '合道守关者', '[{"templateId":36006,"statPercent":140}]', NULL, 16000, 1),
  (1000309, 'IN_LAW_RAID', 3, 'FINAL_BOSS', '合道主宰',   '[{"templateId":36007,"statPercent":160}]', NULL, 26000, 1),
  -- 大乘
  (1000310, 'MA_SAINT_RAID', 1, 'SMALL_BOSS', '噬道圣灵',   '[{"templateId":37005,"statPercent":140}]', NULL, 19000, 1),
  (1000311, 'MA_SAINT_RAID', 2, 'SMALL_BOSS', '证道守关者', '[{"templateId":37006,"statPercent":140}]', NULL, 23000, 1),
  (1000312, 'MA_SAINT_RAID', 3, 'FINAL_BOSS', '证道主宰',   '[{"templateId":37007,"statPercent":160}]', NULL, 38000, 1),
  -- 渡劫
  (1000313, 'TR_TRIB_RAID', 1, 'SMALL_BOSS', '噬道劫灵',   '[{"templateId":38005,"statPercent":140}]', NULL, 27000, 1),
  (1000314, 'TR_TRIB_RAID', 2, 'SMALL_BOSS', '渡劫守关者', '[{"templateId":38006,"statPercent":140}]', NULL, 33000, 1),
  (1000315, 'TR_TRIB_RAID', 3, 'FINAL_BOSS', '天劫主宰',   '[{"templateId":38007,"statPercent":160}]', NULL, 54000, 1),
  -- 飞升
  (1000316, 'AS_IMMORTAL_RAID', 1, 'SMALL_BOSS', '噬道仙灵',   '[{"templateId":39005,"statPercent":140}]', NULL, 38000, 1),
  (1000317, 'AS_IMMORTAL_RAID', 2, 'SMALL_BOSS', '飞升守关者', '[{"templateId":39006,"statPercent":140}]', NULL, 46000, 1),
  (1000318, 'AS_IMMORTAL_RAID', 3, 'FINAL_BOSS', '飞升主宰',   '[{"templateId":39007,"statPercent":160}]', NULL, 76000, 1)
ON DUPLICATE KEY UPDATE raid_code=VALUES(raid_code), stage_index=VALUES(stage_index), stage_type=VALUES(stage_type), name=VALUES(name), npc_group_json=VALUES(npc_group_json), boss_hp=VALUES(boss_hp), enabled=VALUES(enabled);

-- ============ 3) 周本掉落池（本境界材料/装备）============
INSERT INTO raid_loot_pool (id, raid_code, item_template_id, quantity, weight, enabled) VALUES
  (1000301, 'SF_DHARMA_RAID',   64013, 4, 100, 1), (1000302, 'SF_DHARMA_RAID',   64014, 1, 40, 1),
  (1000303, 'VR_VOID_RAID',     66013, 4, 100, 1), (1000304, 'VR_VOID_RAID',     66014, 1, 40, 1),
  (1000305, 'IN_LAW_RAID',      68013, 4, 100, 1), (1000306, 'IN_LAW_RAID',      68014, 1, 40, 1),
  (1000307, 'MA_SAINT_RAID',    70013, 4, 100, 1), (1000308, 'MA_SAINT_RAID',    70014, 1, 40, 1),
  (1000309, 'TR_TRIB_RAID',     72013, 4, 100, 1), (1000310, 'TR_TRIB_RAID',     72014, 1, 40, 1),
  (1000311, 'AS_IMMORTAL_RAID', 74013, 4, 100, 1), (1000312, 'AS_IMMORTAL_RAID', 74014, 1, 40, 1)
ON DUPLICATE KEY UPDATE raid_code=VALUES(raid_code), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity), weight=VALUES(weight), enabled=VALUES(enabled);

-- ============ 4) 灵宠（每境界 1，realm_required + 本境界技能池 + 捕获源=本境界秘境Boss）============
INSERT INTO pet_template (id, code, name, element, rarity, stat_percent_json, skill_pool_json, capture_source_json, description, realm_required, enabled) VALUES
  (1010011, 'PET_SF_DHARMA_SPIRIT',  '法纹灵兽', 'METAL',   'EPIC', '{"hp":38,"attack":40,"defense":34}', '["SF_METAL_DHARMA_BLADE","SF_EARTH_DHARMA_WARD"]', '["SECRET_REALM_BOSS","RAID_SMALL_BOSS"]', '化神法纹孕育的灵兽，金气护主。', 'SOUL_FORMATION',  1),
  (1010012, 'PET_VR_VOID_SPIRIT',    '太虚灵兽', 'WATER',   'EPIC', '{"hp":40,"attack":42,"defense":34}', '["VR_WATER_VOID_SURGE","VR_EARTH_VOID_WARD"]',    '["SECRET_REALM_BOSS","RAID_SMALL_BOSS"]', '炼虚太虚之力孕育的灵兽。',       'VOID_REFINEMENT', 1),
  (1010013, 'PET_IN_LAW_SPIRIT',     '玄合灵兽', 'EARTH',   'EPIC', '{"hp":44,"attack":42,"defense":38}', '["IN_EARTH_LAW_WARD","IN_METAL_LAW_EDGE"]',       '["SECRET_REALM_BOSS","RAID_SMALL_BOSS"]', '合体法则孕育的灵兽，法身厚重。', 'INTEGRATION',     1),
  (1010014, 'PET_MA_SAINT_SPIRIT',   '证道灵兽', 'FIRE',    'EPIC', '{"hp":44,"attack":46,"defense":36}', '["MA_FIRE_SAINT_BLAZE","MA_EARTH_SAINT_WARD"]',   '["SECRET_REALM_BOSS","RAID_SMALL_BOSS"]', '大乘证道之力孕育的灵兽。',       'MAHAYANA',        1),
  (1010015, 'PET_TR_TRIB_SPIRIT',    '渡劫灵兽', 'THUNDER', 'EPIC', '{"hp":46,"attack":48,"defense":38}', '["TR_THUNDER_TRIB_CAGE","TR_EARTH_TRIB_WARD"]',   '["SECRET_REALM_BOSS","RAID_SMALL_BOSS"]', '渡劫雷劫孕育的灵兽，雷霆护主。', 'TRIBULATION',     1),
  (1010016, 'PET_AS_IMMORTAL_SPIRIT','登仙灵兽', 'METAL',   'EPIC', '{"hp":50,"attack":52,"defense":40}', '["AS_METAL_IMMORTAL_EDGE","AS_EARTH_IMMORTAL_WARD"]','["SECRET_REALM_BOSS","RAID_SMALL_BOSS"]', '飞升仙光孕育的灵兽，当世最强宠。', 'ASCENSION',       1)
ON DUPLICATE KEY UPDATE name=VALUES(name), element=VALUES(element), rarity=VALUES(rarity), stat_percent_json=VALUES(stat_percent_json), skill_pool_json=VALUES(skill_pool_json), capture_source_json=VALUES(capture_source_json), description=VALUES(description), realm_required=VALUES(realm_required), enabled=VALUES(enabled);
