-- Phase 5 · 渡劫纵切 Task3-5：渡劫装备 + 丹药 + 配方 + 破境丹激活（仿大乘 V142）。
-- ID：装备 72101-72104；丹药 72201-72203；recipe 88001-88005。破境丹 64001 用大乘可达料(70013/70014)；转 ACTIVE。

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (72101, 'TR_TRIB_BLADE',  '渡劫剑',   'EQUIPMENT', 'LEGENDARY', 'TRIBULATION', '雷劫结晶铸成的本命剑，剑出劫雷随。', 1),
  (72102, 'TR_TRIB_ROBE',   '渡劫劫袍', 'EQUIPMENT', 'LEGENDARY', 'TRIBULATION', '劫力织就的劫袍，护持渡劫劫身。', 1),
  (72103, 'TR_TRIB_TALISMAN','渡劫雷牌','EQUIPMENT', 'EPIC',      'TRIBULATION', '渡劫星砂凝成的雷牌，扩张神识灵海。', 1),
  (72104, 'TR_TRIB_BOOTS',  '踏劫云靴', 'EQUIPMENT', 'EPIC',      'TRIBULATION', '劫力织成的云靴，踏雷劫而行。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000072101, 'ITEM', 72101, 'TR_TRIB_BLADE',   '渡劫剑 装备效果',   'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000072102, 'ITEM', 72102, 'TR_TRIB_ROBE',    '渡劫劫袍 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000072103, 'ITEM', 72103, 'TR_TRIB_TALISMAN','渡劫雷牌 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000072104, 'ITEM', 72104, 'TR_TRIB_BOOTS',   '踏劫云靴 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, target_type, target_code, priority, enabled) VALUES
  (7500000000000072101, 7400000000000072101, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'WEAPON', 10, 1),
  (7500000000000072102, 7400000000000072101, 'STAT_BONUS', 'ATTACK',  'FLAT', 114, NULL, NULL, 40, 1),
  (7500000000000072103, 7400000000000072101, 'STAT_BONUS', 'MP',      'FLAT', 76,  NULL, NULL, 30, 1),
  (7500000000000072111, 7400000000000072102, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'ARMOR', 10, 1),
  (7500000000000072112, 7400000000000072102, 'STAT_BONUS', 'DEFENSE', 'FLAT', 94,  NULL, NULL, 40, 1),
  (7500000000000072113, 7400000000000072102, 'STAT_BONUS', 'HP',      'FLAT', 330, NULL, NULL, 30, 1),
  (7500000000000072121, 7400000000000072103, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'TALISMAN', 10, 1),
  (7500000000000072122, 7400000000000072103, 'STAT_BONUS', 'MP',      'FLAT', 162, NULL, NULL, 40, 1),
  (7500000000000072123, 7400000000000072103, 'STAT_BONUS', 'ATTACK',  'FLAT', 45,  NULL, NULL, 30, 1),
  (7500000000000072131, 7400000000000072104, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'BOOTS', 10, 1),
  (7500000000000072132, 7400000000000072104, 'STAT_BONUS', 'DEFENSE', 'FLAT', 60,  NULL, NULL, 40, 1),
  (7500000000000072133, 7400000000000072104, 'STAT_BONUS', 'HP',      'FLAT', 222, NULL, NULL, 30, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), target_type=VALUES(target_type), target_code=VALUES(target_code), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('equipment.upgrade.material_code.TRIBULATION', 'TR_TRIB_CRYSTAL', '渡劫装备强化材料', 1),
  ('equipment.repair.material_code.TRIBULATION',  'TR_TRIB_CRYSTAL', '渡劫装备修理材料', 1);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled) VALUES
  (5790000000000072101, 10, 72101, 9800, 1, 1),
  (5790000000000072102, 10, 72102, 9000, 1, 1),
  (5790000000000072103, 10, 72103, 7000, 1, 1),
  (5790000000000072104, 10, 72104, 7000, 1, 1)
ON DUPLICATE KEY UPDATE sect_level_required=VALUES(sect_level_required), cost_contribution=VALUES(cost_contribution), weekly_limit=VALUES(weekly_limit), enabled=VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (72201, 'TR_SOUL_MEND_PILL',        '渡劫养魂丹', 'PILL', 'LEGENDARY', 'TRIBULATION', '温养渡劫劫身气血的灵丹。', 1),
  (72202, 'TR_SPIRIT_REPLENISH_PILL', '渡劫灵元丹', 'PILL', 'EPIC',      'TRIBULATION', '补益渡劫神识灵海的丹药。', 1),
  (72203, 'TR_DAO_INSIGHT_PILL',      '渡劫悟道丹', 'PILL', 'LEGENDARY', 'TRIBULATION', '凝聚劫余道韵的丹药，服后修为大进。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000072201, 'ITEM', 72201, 'TR_SOUL_MEND_PILL',        '渡劫养魂丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000072202, 'ITEM', 72202, 'TR_SPIRIT_REPLENISH_PILL', '渡劫灵元丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000072203, 'ITEM', 72203, 'TR_DAO_INSIGHT_PILL',      '渡劫悟道丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000064001, 'ITEM', 64001, 'TRIBULATION_BREAKTHROUGH_PILL', '渡劫破境丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, percent_value, priority, enabled) VALUES
  (7500000000000072201, 7400000000000072201, 'HEAL_HP',     NULL, 'PERCENT', NULL, 70, 101, 1),
  (7500000000000072202, 7400000000000072202, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 60, 101, 1),
  (7500000000000072203, 7400000000000072203, 'ADD_EXP',     NULL, 'FLAT',    18000, NULL, 101, 1),
  (7500000000000064001, 7400000000000064001, 'ADD_EXP',     NULL, 'FLAT',    11000, NULL, 101, 1),
  (7500000000000064002, 7400000000000064001, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 100, 102, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), percent_value=VALUES(percent_value), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT INTO recipe_template (id, code, profession_code, name, min_level, usage_tags_json, success_rate_json, profession_exp, enabled) VALUES
  (88001, 'TR_SOUL_MEND_PILL_RECIPE',        'ALCHEMY',  '炼制渡劫养魂丹', 10, JSON_ARRAY('炼丹','渡劫','疗伤'), JSON_OBJECT('base',100), 560, 1),
  (88002, 'TR_SPIRIT_REPLENISH_PILL_RECIPE', 'ALCHEMY',  '炼制渡劫灵元丹', 10, JSON_ARRAY('炼丹','渡劫','回灵'), JSON_OBJECT('base',100), 540, 1),
  (88003, 'TR_DAO_INSIGHT_PILL_RECIPE',      'ALCHEMY',  '炼制渡劫悟道丹', 10, JSON_ARRAY('炼丹','渡劫','修为'), JSON_OBJECT('base',100), 680, 1),
  (88004, 'TR_BREAKTHROUGH_PILL_RECIPE',     'ALCHEMY',  '炼制渡劫破境丹', 10, JSON_ARRAY('炼丹','渡劫','突破'), JSON_OBJECT('base',100), 760, 1),
  (88005, 'TR_TRIB_BLADE_RECIPE',            'ARTIFACT', '炼制渡劫剑',     10, JSON_ARRAY('炼器','渡劫','武器'), JSON_OBJECT('base',100), 700, 1)
ON DUPLICATE KEY UPDATE profession_code=VALUES(profession_code), name=VALUES(name), min_level=VALUES(min_level), usage_tags_json=VALUES(usage_tags_json), success_rate_json=VALUES(success_rate_json), profession_exp=VALUES(profession_exp), enabled=VALUES(enabled);

INSERT INTO recipe_input (id, recipe_id, item_template_id, quantity) VALUES
  (8800100001, 88001, 72011, 3),
  (8800200001, 88002, 72011, 2), (8800200002, 88002, 72012, 2),
  (8800300001, 88003, 72014, 1), (8800300002, 88003, 72011, 3),
  (8800400001, 88004, 70013, 2), (8800400002, 88004, 70014, 1),
  (8800500001, 88005, 72013, 5)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

INSERT INTO recipe_output (id, recipe_id, item_template_id, quantity) VALUES
  (8810100001, 88001, 72201, 1),
  (8810200001, 88002, 72202, 1),
  (8810300001, 88003, 72203, 1),
  (8810400001, 88004, 64001, 1),
  (8810500001, 88005, 72101, 1)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

UPDATE breakthrough_requirement SET status='ACTIVE' WHERE source_realm='MAHAYANA' AND item_template_id=64001;
