-- Phase 4 · 大乘纵切 Task3-5：大乘装备 + 丹药 + 配方 + 破境丹激活（仿合体 V138）。
-- ID：装备 70101-70104；丹药 70201-70203；recipe 87001-87005。破境丹 63001 用合体可达料(68013/68014)；转 ACTIVE。

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (70101, 'MA_SAINT_BLADE',  '证道剑',   'EQUIPMENT', 'LEGENDARY', 'MAHAYANA', '证道圣晶铸成的本命剑，剑出证道随。', 1),
  (70102, 'MA_SAINT_ROBE',   '证道圣袍', 'EQUIPMENT', 'LEGENDARY', 'MAHAYANA', '证道之力织就的圣袍，护持大乘圣身。', 1),
  (70103, 'MA_SAINT_TALISMAN','大乘圣牌','EQUIPMENT', 'EPIC',      'MAHAYANA', '大乘星砂凝成的圣牌，扩张神识灵海。', 1),
  (70104, 'MA_SAINT_BOOTS',  '踏圣云靴', 'EQUIPMENT', 'EPIC',      'MAHAYANA', '证道之力织成的云靴，踏圣道而行。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000070101, 'ITEM', 70101, 'MA_SAINT_BLADE',   '证道剑 装备效果',   'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000070102, 'ITEM', 70102, 'MA_SAINT_ROBE',    '证道圣袍 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000070103, 'ITEM', 70103, 'MA_SAINT_TALISMAN','大乘圣牌 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000070104, 'ITEM', 70104, 'MA_SAINT_BOOTS',   '踏圣云靴 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, target_type, target_code, priority, enabled) VALUES
  (7500000000000070101, 7400000000000070101, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'WEAPON', 10, 1),
  (7500000000000070102, 7400000000000070101, 'STAT_BONUS', 'ATTACK',  'FLAT', 91,  NULL, NULL, 40, 1),
  (7500000000000070103, 7400000000000070101, 'STAT_BONUS', 'MP',      'FLAT', 60,  NULL, NULL, 30, 1),
  (7500000000000070111, 7400000000000070102, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'ARMOR', 10, 1),
  (7500000000000070112, 7400000000000070102, 'STAT_BONUS', 'DEFENSE', 'FLAT', 75,  NULL, NULL, 40, 1),
  (7500000000000070113, 7400000000000070102, 'STAT_BONUS', 'HP',      'FLAT', 264, NULL, NULL, 30, 1),
  (7500000000000070121, 7400000000000070103, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'TALISMAN', 10, 1),
  (7500000000000070122, 7400000000000070103, 'STAT_BONUS', 'MP',      'FLAT', 130, NULL, NULL, 40, 1),
  (7500000000000070123, 7400000000000070103, 'STAT_BONUS', 'ATTACK',  'FLAT', 36,  NULL, NULL, 30, 1),
  (7500000000000070131, 7400000000000070104, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'BOOTS', 10, 1),
  (7500000000000070132, 7400000000000070104, 'STAT_BONUS', 'DEFENSE', 'FLAT', 48,  NULL, NULL, 40, 1),
  (7500000000000070133, 7400000000000070104, 'STAT_BONUS', 'HP',      'FLAT', 178, NULL, NULL, 30, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), target_type=VALUES(target_type), target_code=VALUES(target_code), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('equipment.upgrade.material_code.MAHAYANA', 'MA_SAINT_CRYSTAL', '大乘装备强化材料', 1),
  ('equipment.repair.material_code.MAHAYANA',  'MA_SAINT_CRYSTAL', '大乘装备修理材料', 1);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled) VALUES
  (5790000000000070101, 10, 70101, 7000, 1, 1),
  (5790000000000070102, 10, 70102, 6400, 1, 1),
  (5790000000000070103, 10, 70103, 5000, 1, 1),
  (5790000000000070104, 10, 70104, 5000, 1, 1)
ON DUPLICATE KEY UPDATE sect_level_required=VALUES(sect_level_required), cost_contribution=VALUES(cost_contribution), weekly_limit=VALUES(weekly_limit), enabled=VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (70201, 'MA_SOUL_MEND_PILL',        '大乘养魂丹', 'PILL', 'LEGENDARY', 'MAHAYANA', '温养大乘圣身气血的灵丹。', 1),
  (70202, 'MA_SPIRIT_REPLENISH_PILL', '大乘灵元丹', 'PILL', 'EPIC',      'MAHAYANA', '补益大乘神识灵海的丹药。', 1),
  (70203, 'MA_DAO_INSIGHT_PILL',      '大乘悟道丹', 'PILL', 'LEGENDARY', 'MAHAYANA', '凝聚证道道韵的丹药，服后修为大进。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000070201, 'ITEM', 70201, 'MA_SOUL_MEND_PILL',        '大乘养魂丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000070202, 'ITEM', 70202, 'MA_SPIRIT_REPLENISH_PILL', '大乘灵元丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000070203, 'ITEM', 70203, 'MA_DAO_INSIGHT_PILL',      '大乘悟道丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000063001, 'ITEM', 63001, 'MAHAYANA_BREAKTHROUGH_PILL', '大乘破境丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, percent_value, priority, enabled) VALUES
  (7500000000000070201, 7400000000000070201, 'HEAL_HP',     NULL, 'PERCENT', NULL, 70, 101, 1),
  (7500000000000070202, 7400000000000070202, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 60, 101, 1),
  (7500000000000070203, 7400000000000070203, 'ADD_EXP',     NULL, 'FLAT',    8000, NULL, 101, 1),
  (7500000000000063001, 7400000000000063001, 'ADD_EXP',     NULL, 'FLAT',    5000, NULL, 101, 1),
  (7500000000000063002, 7400000000000063001, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 100, 102, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), percent_value=VALUES(percent_value), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT INTO recipe_template (id, code, profession_code, name, min_level, usage_tags_json, success_rate_json, profession_exp, enabled) VALUES
  (87001, 'MA_SOUL_MEND_PILL_RECIPE',        'ALCHEMY',  '炼制大乘养魂丹', 9, JSON_ARRAY('炼丹','大乘','疗伤'), JSON_OBJECT('base',100), 460, 1),
  (87002, 'MA_SPIRIT_REPLENISH_PILL_RECIPE', 'ALCHEMY',  '炼制大乘灵元丹', 9, JSON_ARRAY('炼丹','大乘','回灵'), JSON_OBJECT('base',100), 440, 1),
  (87003, 'MA_DAO_INSIGHT_PILL_RECIPE',      'ALCHEMY',  '炼制大乘悟道丹', 10, JSON_ARRAY('炼丹','大乘','修为'), JSON_OBJECT('base',100), 560, 1),
  (87004, 'MA_BREAKTHROUGH_PILL_RECIPE',     'ALCHEMY',  '炼制大乘破境丹', 9, JSON_ARRAY('炼丹','大乘','突破'), JSON_OBJECT('base',100), 620, 1),
  (87005, 'MA_SAINT_BLADE_RECIPE',           'ARTIFACT', '炼制证道剑',     10, JSON_ARRAY('炼器','大乘','武器'), JSON_OBJECT('base',100), 580, 1)
ON DUPLICATE KEY UPDATE profession_code=VALUES(profession_code), name=VALUES(name), min_level=VALUES(min_level), usage_tags_json=VALUES(usage_tags_json), success_rate_json=VALUES(success_rate_json), profession_exp=VALUES(profession_exp), enabled=VALUES(enabled);

INSERT INTO recipe_input (id, recipe_id, item_template_id, quantity) VALUES
  (8700100001, 87001, 70011, 3),
  (8700200001, 87002, 70011, 2), (8700200002, 87002, 70012, 2),
  (8700300001, 87003, 70014, 1), (8700300002, 87003, 70011, 3),
  (8700400001, 87004, 68013, 2), (8700400002, 87004, 68014, 1),
  (8700500001, 87005, 70013, 5)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

INSERT INTO recipe_output (id, recipe_id, item_template_id, quantity) VALUES
  (8710100001, 87001, 70201, 1),
  (8710200001, 87002, 70202, 1),
  (8710300001, 87003, 70203, 1),
  (8710400001, 87004, 63001, 1),
  (8710500001, 87005, 70101, 1)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

UPDATE breakthrough_requirement SET status='ACTIVE' WHERE source_realm='INTEGRATION' AND item_template_id=63001;
