-- Phase 3 · 合体纵切 Task3-5：合体装备 + 丹药 + 配方 + 破境丹激活（仿炼虚 V134）。
-- ID：装备 68101-68104；丹药 68201-68203；recipe 86001-86005。破境丹 62001 用炼虚可达料(66013/66014)；转 ACTIVE。

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (68101, 'IN_LAW_BLADE',  '合道剑',   'EQUIPMENT', 'LEGENDARY', 'INTEGRATION', '法则结晶铸成的本命剑，剑出法则随。', 1),
  (68102, 'IN_LAW_ROBE',   '合道法袍', 'EQUIPMENT', 'LEGENDARY', 'INTEGRATION', '法则织就的法袍，护持合体法身。', 1),
  (68103, 'IN_XUAN_TALISMAN','玄合法牌','EQUIPMENT', 'EPIC',     'INTEGRATION', '玄合星砂凝成的法牌，扩张神识灵海。', 1),
  (68104, 'IN_LAW_BOOTS',  '踏法云靴', 'EQUIPMENT', 'EPIC',      'INTEGRATION', '法则织成的云靴，踏法则而行。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000068101, 'ITEM', 68101, 'IN_LAW_BLADE',    '合道剑 装备效果',   'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000068102, 'ITEM', 68102, 'IN_LAW_ROBE',     '合道法袍 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000068103, 'ITEM', 68103, 'IN_XUAN_TALISMAN','玄合法牌 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000068104, 'ITEM', 68104, 'IN_LAW_BOOTS',    '踏法云靴 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, target_type, target_code, priority, enabled) VALUES
  (7500000000000068101, 7400000000000068101, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'WEAPON', 10, 1),
  (7500000000000068102, 7400000000000068101, 'STAT_BONUS', 'ATTACK',  'FLAT', 73,  NULL, NULL, 40, 1),
  (7500000000000068103, 7400000000000068101, 'STAT_BONUS', 'MP',      'FLAT', 48,  NULL, NULL, 30, 1),
  (7500000000000068111, 7400000000000068102, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'ARMOR', 10, 1),
  (7500000000000068112, 7400000000000068102, 'STAT_BONUS', 'DEFENSE', 'FLAT', 60,  NULL, NULL, 40, 1),
  (7500000000000068113, 7400000000000068102, 'STAT_BONUS', 'HP',      'FLAT', 210, NULL, NULL, 30, 1),
  (7500000000000068121, 7400000000000068103, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'TALISMAN', 10, 1),
  (7500000000000068122, 7400000000000068103, 'STAT_BONUS', 'MP',      'FLAT', 104, NULL, NULL, 40, 1),
  (7500000000000068123, 7400000000000068103, 'STAT_BONUS', 'ATTACK',  'FLAT', 29,  NULL, NULL, 30, 1),
  (7500000000000068131, 7400000000000068104, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'BOOTS', 10, 1),
  (7500000000000068132, 7400000000000068104, 'STAT_BONUS', 'DEFENSE', 'FLAT', 38,  NULL, NULL, 40, 1),
  (7500000000000068133, 7400000000000068104, 'STAT_BONUS', 'HP',      'FLAT', 142, NULL, NULL, 30, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), target_type=VALUES(target_type), target_code=VALUES(target_code), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('equipment.upgrade.material_code.INTEGRATION', 'IN_LAW_CRYSTAL', '合体装备强化材料', 1),
  ('equipment.repair.material_code.INTEGRATION',  'IN_LAW_CRYSTAL', '合体装备修理材料', 1);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled) VALUES
  (5790000000000068101, 10, 68101, 5000, 1, 1),
  (5790000000000068102, 10, 68102, 4600, 1, 1),
  (5790000000000068103, 10, 68103, 3500, 1, 1),
  (5790000000000068104, 10, 68104, 3500, 1, 1)
ON DUPLICATE KEY UPDATE sect_level_required=VALUES(sect_level_required), cost_contribution=VALUES(cost_contribution), weekly_limit=VALUES(weekly_limit), enabled=VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (68201, 'IN_SOUL_MEND_PILL',        '合体养魂丹', 'PILL', 'LEGENDARY', 'INTEGRATION', '温养合体法身气血的灵丹。', 1),
  (68202, 'IN_SPIRIT_REPLENISH_PILL', '合体灵元丹', 'PILL', 'EPIC',      'INTEGRATION', '补益合体神识灵海的丹药。', 1),
  (68203, 'IN_DAO_INSIGHT_PILL',      '合体悟道丹', 'PILL', 'LEGENDARY', 'INTEGRATION', '凝聚合道道韵的丹药，服后修为大进。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000068201, 'ITEM', 68201, 'IN_SOUL_MEND_PILL',        '合体养魂丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000068202, 'ITEM', 68202, 'IN_SPIRIT_REPLENISH_PILL', '合体灵元丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000068203, 'ITEM', 68203, 'IN_DAO_INSIGHT_PILL',      '合体悟道丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000062001, 'ITEM', 62001, 'INTEGRATION_BREAKTHROUGH_PILL', '合体破境丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, percent_value, priority, enabled) VALUES
  (7500000000000068201, 7400000000000068201, 'HEAL_HP',     NULL, 'PERCENT', NULL, 70, 101, 1),
  (7500000000000068202, 7400000000000068202, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 60, 101, 1),
  (7500000000000068203, 7400000000000068203, 'ADD_EXP',     NULL, 'FLAT',    3600, NULL, 101, 1),
  (7500000000000062001, 7400000000000062001, 'ADD_EXP',     NULL, 'FLAT',    2200, NULL, 101, 1),
  (7500000000000062002, 7400000000000062001, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 100, 102, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), percent_value=VALUES(percent_value), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT INTO recipe_template (id, code, profession_code, name, min_level, usage_tags_json, success_rate_json, profession_exp, enabled) VALUES
  (86001, 'IN_SOUL_MEND_PILL_RECIPE',        'ALCHEMY',  '炼制合体养魂丹', 8, JSON_ARRAY('炼丹','合体','疗伤'), JSON_OBJECT('base',100), 380, 1),
  (86002, 'IN_SPIRIT_REPLENISH_PILL_RECIPE', 'ALCHEMY',  '炼制合体灵元丹', 8, JSON_ARRAY('炼丹','合体','回灵'), JSON_OBJECT('base',100), 360, 1),
  (86003, 'IN_DAO_INSIGHT_PILL_RECIPE',      'ALCHEMY',  '炼制合体悟道丹', 9, JSON_ARRAY('炼丹','合体','修为'), JSON_OBJECT('base',100), 460, 1),
  (86004, 'IN_BREAKTHROUGH_PILL_RECIPE',     'ALCHEMY',  '炼制合体破境丹', 8, JSON_ARRAY('炼丹','合体','突破'), JSON_OBJECT('base',100), 520, 1),
  (86005, 'IN_LAW_BLADE_RECIPE',             'ARTIFACT', '炼制合道剑',     9, JSON_ARRAY('炼器','合体','武器'), JSON_OBJECT('base',100), 480, 1)
ON DUPLICATE KEY UPDATE profession_code=VALUES(profession_code), name=VALUES(name), min_level=VALUES(min_level), usage_tags_json=VALUES(usage_tags_json), success_rate_json=VALUES(success_rate_json), profession_exp=VALUES(profession_exp), enabled=VALUES(enabled);

INSERT INTO recipe_input (id, recipe_id, item_template_id, quantity) VALUES
  (8600100001, 86001, 68011, 3),
  (8600200001, 86002, 68011, 2), (8600200002, 86002, 68012, 2),
  (8600300001, 86003, 68014, 1), (8600300002, 86003, 68011, 3),
  (8600400001, 86004, 66013, 2), (8600400002, 86004, 66014, 1),
  (8600500001, 86005, 68013, 5)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

INSERT INTO recipe_output (id, recipe_id, item_template_id, quantity) VALUES
  (8610100001, 86001, 68201, 1),
  (8610200001, 86002, 68202, 1),
  (8610300001, 86003, 68203, 1),
  (8610400001, 86004, 62001, 1),
  (8610500001, 86005, 68101, 1)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

UPDATE breakthrough_requirement SET status='ACTIVE' WHERE source_realm='VOID_REFINEMENT' AND item_template_id=62001;
