-- 后期内容大扩展 Phase 1 · 化神纵切 Task3：化神装备整套（4 槽位）+ effect_rule 四维 + 强化/修理材料键 + 宗门商店入边。
-- 效果存 effect_rule(EQUIPMENT)+effect_rule_item(EQUIPMENT_SLOT+STAT_BONUS)。ID：item 64101-64104；effect_rule 7400..64101。

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (64101, 'SF_DHARMA_BLADE',  '法天剑',   'EQUIPMENT', 'LEGENDARY', 'SOUL_FORMATION', '法纹碎片淬炼的化神本命剑，剑出法随。', 1),
  (64102, 'SF_DHARMA_ROBE',   '法天道袍', 'EQUIPMENT', 'LEGENDARY', 'SOUL_FORMATION', '以法纹织就的道袍，护持化神法身。', 1),
  (64103, 'SF_VOID_TALISMAN', '虚空法牌', 'EQUIPMENT', 'EPIC',      'SOUL_FORMATION', '虚空符砂凝成的法牌，扩张神识灵海。', 1),
  (64104, 'SF_CLOUD_BOOTS',   '踏天云靴', 'EQUIPMENT', 'EPIC',      'SOUL_FORMATION', '御风法则织成的云靴，进退如风。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000064101, 'ITEM', 64101, 'SF_DHARMA_BLADE',  '法天剑 装备效果',   'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000064102, 'ITEM', 64102, 'SF_DHARMA_ROBE',   '法天道袍 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000064103, 'ITEM', 64103, 'SF_VOID_TALISMAN', '虚空法牌 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000064104, 'ITEM', 64104, 'SF_CLOUD_BOOTS',   '踏天云靴 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, target_type, target_code, priority, enabled) VALUES
  -- 武器
  (7500000000000064101, 7400000000000064101, 'EQUIPMENT_SLOT', NULL,      'CODE', NULL, 'EQUIPMENT_SLOT', 'WEAPON', 10, 1),
  (7500000000000064102, 7400000000000064101, 'STAT_BONUS',     'ATTACK',  'FLAT', 46,   NULL, NULL, 40, 1),
  (7500000000000064103, 7400000000000064101, 'STAT_BONUS',     'MP',      'FLAT', 30,   NULL, NULL, 30, 1),
  -- 护甲
  (7500000000000064111, 7400000000000064102, 'EQUIPMENT_SLOT', NULL,      'CODE', NULL, 'EQUIPMENT_SLOT', 'ARMOR', 10, 1),
  (7500000000000064112, 7400000000000064102, 'STAT_BONUS',     'DEFENSE', 'FLAT', 38,   NULL, NULL, 40, 1),
  (7500000000000064113, 7400000000000064102, 'STAT_BONUS',     'HP',      'FLAT', 130,  NULL, NULL, 30, 1),
  -- 法牌(饰品)
  (7500000000000064121, 7400000000000064103, 'EQUIPMENT_SLOT', NULL,      'CODE', NULL, 'EQUIPMENT_SLOT', 'TALISMAN', 10, 1),
  (7500000000000064122, 7400000000000064103, 'STAT_BONUS',     'MP',      'FLAT', 64,   NULL, NULL, 40, 1),
  (7500000000000064123, 7400000000000064103, 'STAT_BONUS',     'ATTACK',  'FLAT', 18,   NULL, NULL, 30, 1),
  -- 靴
  (7500000000000064131, 7400000000000064104, 'EQUIPMENT_SLOT', NULL,      'CODE', NULL, 'EQUIPMENT_SLOT', 'BOOTS', 10, 1),
  (7500000000000064132, 7400000000000064104, 'STAT_BONUS',     'DEFENSE', 'FLAT', 24,   NULL, NULL, 40, 1),
  (7500000000000064133, 7400000000000064104, 'STAT_BONUS',     'HP',      'FLAT', 88,   NULL, NULL, 30, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), target_type=VALUES(target_type), target_code=VALUES(target_code), priority=VALUES(priority), enabled=VALUES(enabled);

-- 强化/修理材料键
INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('equipment.upgrade.material_code.SOUL_FORMATION', 'SF_DHARMA_FRAGMENT', '化神装备强化材料', 1),
  ('equipment.repair.material_code.SOUL_FORMATION',  'SF_DHARMA_FRAGMENT', '化神装备修理材料', 1);

-- 获取入边：宗门商店（sect_level_required 在 1-10 内取高档 8）
INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled) VALUES
  (5790000000000064101, 8, 64101, 2600, 1, 1),
  (5790000000000064102, 8, 64102, 2400, 1, 1),
  (5790000000000064103, 8, 64103, 1800, 1, 1),
  (5790000000000064104, 8, 64104, 1800, 1, 1)
ON DUPLICATE KEY UPDATE sect_level_required=VALUES(sect_level_required), cost_contribution=VALUES(cost_contribution), weekly_limit=VALUES(weekly_limit), enabled=VALUES(enabled);
