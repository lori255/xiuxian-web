-- Phase 2 · 炼虚纵切 Task3-5：炼虚装备整套 + 丹药 + 配方 + 破境丹激活（仿化神 V129+V130）。
-- ID：装备 66101-66104；丹药 66201-66203；effect_rule 7400..；recipe 85001-85005。
-- 破境丹 61001 配方用化神可达料(64013/64014)，§12.3 突破料须 breaking-from(化神)可达；转 status=ACTIVE。

-- ===== 装备 =====
INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (66101, 'VR_VOID_BLADE',  '太虚剑',   'EQUIPMENT', 'LEGENDARY', 'VOID_REFINEMENT', '返虚晶髓铸成的本命剑，剑开太虚。', 1),
  (66102, 'VR_VOID_ROBE',   '太虚道袍', 'EQUIPMENT', 'LEGENDARY', 'VOID_REFINEMENT', '太虚法则织就的道袍，护持返虚法身。', 1),
  (66103, 'VR_STAR_TALISMAN','周天星牌','EQUIPMENT', 'EPIC',      'VOID_REFINEMENT', '周天星砂凝成的法牌，扩张神识灵海。', 1),
  (66104, 'VR_VOID_BOOTS',  '踏虚云靴', 'EQUIPMENT', 'EPIC',      'VOID_REFINEMENT', '太虚法则织成的云靴，瞬息千里。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000066101, 'ITEM', 66101, 'VR_VOID_BLADE',   '太虚剑 装备效果',   'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000066102, 'ITEM', 66102, 'VR_VOID_ROBE',    '太虚道袍 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000066103, 'ITEM', 66103, 'VR_STAR_TALISMAN','周天星牌 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000066104, 'ITEM', 66104, 'VR_VOID_BOOTS',   '踏虚云靴 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, target_type, target_code, priority, enabled) VALUES
  (7500000000000066101, 7400000000000066101, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'WEAPON', 10, 1),
  (7500000000000066102, 7400000000000066101, 'STAT_BONUS', 'ATTACK',  'FLAT', 58,  NULL, NULL, 40, 1),
  (7500000000000066103, 7400000000000066101, 'STAT_BONUS', 'MP',      'FLAT', 38,  NULL, NULL, 30, 1),
  (7500000000000066111, 7400000000000066102, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'ARMOR', 10, 1),
  (7500000000000066112, 7400000000000066102, 'STAT_BONUS', 'DEFENSE', 'FLAT', 48,  NULL, NULL, 40, 1),
  (7500000000000066113, 7400000000000066102, 'STAT_BONUS', 'HP',      'FLAT', 165, NULL, NULL, 30, 1),
  (7500000000000066121, 7400000000000066103, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'TALISMAN', 10, 1),
  (7500000000000066122, 7400000000000066103, 'STAT_BONUS', 'MP',      'FLAT', 82,  NULL, NULL, 40, 1),
  (7500000000000066123, 7400000000000066103, 'STAT_BONUS', 'ATTACK',  'FLAT', 23,  NULL, NULL, 30, 1),
  (7500000000000066131, 7400000000000066104, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'BOOTS', 10, 1),
  (7500000000000066132, 7400000000000066104, 'STAT_BONUS', 'DEFENSE', 'FLAT', 30,  NULL, NULL, 40, 1),
  (7500000000000066133, 7400000000000066104, 'STAT_BONUS', 'HP',      'FLAT', 112, NULL, NULL, 30, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), target_type=VALUES(target_type), target_code=VALUES(target_code), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('equipment.upgrade.material_code.VOID_REFINEMENT', 'VR_VOID_MARROW', '炼虚装备强化材料', 1),
  ('equipment.repair.material_code.VOID_REFINEMENT',  'VR_VOID_MARROW', '炼虚装备修理材料', 1);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled) VALUES
  (5790000000000066101, 9, 66101, 3600, 1, 1),
  (5790000000000066102, 9, 66102, 3300, 1, 1),
  (5790000000000066103, 9, 66103, 2500, 1, 1),
  (5790000000000066104, 9, 66104, 2500, 1, 1)
ON DUPLICATE KEY UPDATE sect_level_required=VALUES(sect_level_required), cost_contribution=VALUES(cost_contribution), weekly_limit=VALUES(weekly_limit), enabled=VALUES(enabled);

-- ===== 丹药 =====
INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (66201, 'VR_SOUL_MEND_PILL',        '炼虚养魂丹', 'PILL', 'LEGENDARY', 'VOID_REFINEMENT', '温养返虚法身气血的灵丹。', 1),
  (66202, 'VR_SPIRIT_REPLENISH_PILL', '炼虚灵元丹', 'PILL', 'EPIC',      'VOID_REFINEMENT', '补益返虚神识灵海的丹药。', 1),
  (66203, 'VR_DAO_INSIGHT_PILL',      '炼虚悟道丹', 'PILL', 'LEGENDARY', 'VOID_REFINEMENT', '凝聚太虚道韵的丹药，服后修为大进。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000066201, 'ITEM', 66201, 'VR_SOUL_MEND_PILL',        '炼虚养魂丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000066202, 'ITEM', 66202, 'VR_SPIRIT_REPLENISH_PILL', '炼虚灵元丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000066203, 'ITEM', 66203, 'VR_DAO_INSIGHT_PILL',      '炼虚悟道丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000061001, 'ITEM', 61001, 'VOID_REFINEMENT_BREAKTHROUGH_PILL', '炼虚破境丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, percent_value, priority, enabled) VALUES
  (7500000000000066201, 7400000000000066201, 'HEAL_HP',     NULL, 'PERCENT', NULL, 70, 101, 1),
  (7500000000000066202, 7400000000000066202, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 60, 101, 1),
  (7500000000000066203, 7400000000000066203, 'ADD_EXP',     NULL, 'FLAT',    1500, NULL, 101, 1),
  (7500000000000061001, 7400000000000061001, 'ADD_EXP',     NULL, 'FLAT',    1000, NULL, 101, 1),
  (7500000000000061002, 7400000000000061001, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 100, 102, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), percent_value=VALUES(percent_value), priority=VALUES(priority), enabled=VALUES(enabled);

-- ===== 配方 =====
INSERT INTO recipe_template (id, code, profession_code, name, min_level, usage_tags_json, success_rate_json, profession_exp, enabled) VALUES
  (85001, 'VR_SOUL_MEND_PILL_RECIPE',        'ALCHEMY',  '炼制炼虚养魂丹', 7, JSON_ARRAY('炼丹','炼虚','疗伤'), JSON_OBJECT('base',100), 300, 1),
  (85002, 'VR_SPIRIT_REPLENISH_PILL_RECIPE', 'ALCHEMY',  '炼制炼虚灵元丹', 7, JSON_ARRAY('炼丹','炼虚','回灵'), JSON_OBJECT('base',100), 280, 1),
  (85003, 'VR_DAO_INSIGHT_PILL_RECIPE',      'ALCHEMY',  '炼制炼虚悟道丹', 8, JSON_ARRAY('炼丹','炼虚','修为'), JSON_OBJECT('base',100), 380, 1),
  (85004, 'VR_BREAKTHROUGH_PILL_RECIPE',     'ALCHEMY',  '炼制炼虚破境丹', 7, JSON_ARRAY('炼丹','炼虚','突破'), JSON_OBJECT('base',100), 420, 1),
  (85005, 'VR_VOID_BLADE_RECIPE',            'ARTIFACT', '炼制太虚剑',     8, JSON_ARRAY('炼器','炼虚','武器'), JSON_OBJECT('base',100), 400, 1)
ON DUPLICATE KEY UPDATE profession_code=VALUES(profession_code), name=VALUES(name), min_level=VALUES(min_level), usage_tags_json=VALUES(usage_tags_json), success_rate_json=VALUES(success_rate_json), profession_exp=VALUES(profession_exp), enabled=VALUES(enabled);

-- 配方输入：炼虚料炼炼虚物；破境丹用化神可达料(64013法纹碎片/64014登仙核)
INSERT INTO recipe_input (id, recipe_id, item_template_id, quantity) VALUES
  (8500100001, 85001, 66011, 3),
  (8500200001, 85002, 66011, 2), (8500200002, 85002, 66012, 2),
  (8500300001, 85003, 66014, 1), (8500300002, 85003, 66011, 3),
  (8500400001, 85004, 64013, 2), (8500400002, 85004, 64014, 1),
  (8500500001, 85005, 66013, 5)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

INSERT INTO recipe_output (id, recipe_id, item_template_id, quantity) VALUES
  (8510100001, 85001, 66201, 1),
  (8510200001, 85002, 66202, 1),
  (8510300001, 85003, 66203, 1),
  (8510400001, 85004, 61001, 1),
  (8510500001, 85005, 66101, 1)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

-- ===== 激活炼虚突破链 =====
UPDATE breakthrough_requirement SET status='ACTIVE' WHERE source_realm='SOUL_FORMATION' AND item_template_id=61001;
