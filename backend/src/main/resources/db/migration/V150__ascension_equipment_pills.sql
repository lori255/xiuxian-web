-- Phase 6 · 飞升纵切 Task3-5：飞升装备 + 丹药 + 配方 + 破境丹激活（仿渡劫 V146）。
-- ID：装备 74101-74104；丹药 74201-74203；recipe 89001-89005。破境丹 65001 用渡劫可达料(72013/72014)；转 ACTIVE。

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (74101, 'AS_IMMORTAL_BLADE',  '飞升剑',   'EQUIPMENT', 'LEGENDARY', 'ASCENSION', '仙劫结晶铸成的本命剑，剑出仙光随。', 1),
  (74102, 'AS_IMMORTAL_ROBE',   '飞升仙袍', 'EQUIPMENT', 'LEGENDARY', 'ASCENSION', '仙光织就的仙袍，护持飞升仙身。', 1),
  (74103, 'AS_IMMORTAL_TALISMAN','飞升仙牌','EQUIPMENT', 'EPIC',      'ASCENSION', '飞升星砂凝成的仙牌，扩张神识灵海。', 1),
  (74104, 'AS_IMMORTAL_BOOTS',  '踏仙云靴', 'EQUIPMENT', 'EPIC',      'ASCENSION', '仙光织成的云靴，踏仙光而行。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000074101, 'ITEM', 74101, 'AS_IMMORTAL_BLADE',   '飞升剑 装备效果',   'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000074102, 'ITEM', 74102, 'AS_IMMORTAL_ROBE',    '飞升仙袍 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000074103, 'ITEM', 74103, 'AS_IMMORTAL_TALISMAN','飞升仙牌 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1),
  (7400000000000074104, 'ITEM', 74104, 'AS_IMMORTAL_BOOTS',   '踏仙云靴 装备效果', 'EQUIPMENT', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, target_type, target_code, priority, enabled) VALUES
  (7500000000000074101, 7400000000000074101, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'WEAPON', 10, 1),
  (7500000000000074102, 7400000000000074101, 'STAT_BONUS', 'ATTACK',  'FLAT', 142, NULL, NULL, 40, 1),
  (7500000000000074103, 7400000000000074101, 'STAT_BONUS', 'MP',      'FLAT', 94,  NULL, NULL, 30, 1),
  (7500000000000074111, 7400000000000074102, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'ARMOR', 10, 1),
  (7500000000000074112, 7400000000000074102, 'STAT_BONUS', 'DEFENSE', 'FLAT', 118, NULL, NULL, 40, 1),
  (7500000000000074113, 7400000000000074102, 'STAT_BONUS', 'HP',      'FLAT', 412, NULL, NULL, 30, 1),
  (7500000000000074121, 7400000000000074103, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'TALISMAN', 10, 1),
  (7500000000000074122, 7400000000000074103, 'STAT_BONUS', 'MP',      'FLAT', 202, NULL, NULL, 40, 1),
  (7500000000000074123, 7400000000000074103, 'STAT_BONUS', 'ATTACK',  'FLAT', 56,  NULL, NULL, 30, 1),
  (7500000000000074131, 7400000000000074104, 'EQUIPMENT_SLOT', NULL, 'CODE', NULL, 'EQUIPMENT_SLOT', 'BOOTS', 10, 1),
  (7500000000000074132, 7400000000000074104, 'STAT_BONUS', 'DEFENSE', 'FLAT', 75,  NULL, NULL, 40, 1),
  (7500000000000074133, 7400000000000074104, 'STAT_BONUS', 'HP',      'FLAT', 278, NULL, NULL, 30, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), target_type=VALUES(target_type), target_code=VALUES(target_code), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('equipment.upgrade.material_code.ASCENSION', 'AS_IMMORTAL_CRYSTAL', '飞升装备强化材料', 1),
  ('equipment.repair.material_code.ASCENSION',  'AS_IMMORTAL_CRYSTAL', '飞升装备修理材料', 1);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled) VALUES
  (5790000000000074101, 10, 74101, 13600, 1, 1),
  (5790000000000074102, 10, 74102, 12400, 1, 1),
  (5790000000000074103, 10, 74103, 9600, 1, 1),
  (5790000000000074104, 10, 74104, 9600, 1, 1)
ON DUPLICATE KEY UPDATE sect_level_required=VALUES(sect_level_required), cost_contribution=VALUES(cost_contribution), weekly_limit=VALUES(weekly_limit), enabled=VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (74201, 'AS_SOUL_MEND_PILL',        '飞升养魂丹', 'PILL', 'LEGENDARY', 'ASCENSION', '温养飞升仙身气血的灵丹。', 1),
  (74202, 'AS_SPIRIT_REPLENISH_PILL', '飞升灵元丹', 'PILL', 'EPIC',      'ASCENSION', '补益飞升神识灵海的丹药。', 1),
  (74203, 'AS_DAO_INSIGHT_PILL',      '飞升悟道丹', 'PILL', 'LEGENDARY', 'ASCENSION', '凝聚飞升道韵的丹药，服后修为大进。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000074201, 'ITEM', 74201, 'AS_SOUL_MEND_PILL',        '飞升养魂丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000074202, 'ITEM', 74202, 'AS_SPIRIT_REPLENISH_PILL', '飞升灵元丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000074203, 'ITEM', 74203, 'AS_DAO_INSIGHT_PILL',      '飞升悟道丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000065001, 'ITEM', 65001, 'ASCENSION_BREAKTHROUGH_PILL', '飞升破境丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, percent_value, priority, enabled) VALUES
  (7500000000000074201, 7400000000000074201, 'HEAL_HP',     NULL, 'PERCENT', NULL, 70, 101, 1),
  (7500000000000074202, 7400000000000074202, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 60, 101, 1),
  (7500000000000074203, 7400000000000074203, 'ADD_EXP',     NULL, 'FLAT',    40000, NULL, 101, 1),
  (7500000000000065001, 7400000000000065001, 'ADD_EXP',     NULL, 'FLAT',    25000, NULL, 101, 1),
  (7500000000000065002, 7400000000000065001, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 100, 102, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), percent_value=VALUES(percent_value), priority=VALUES(priority), enabled=VALUES(enabled);

INSERT INTO recipe_template (id, code, profession_code, name, min_level, usage_tags_json, success_rate_json, profession_exp, enabled) VALUES
  (89001, 'AS_SOUL_MEND_PILL_RECIPE',        'ALCHEMY',  '炼制飞升养魂丹', 10, JSON_ARRAY('炼丹','飞升','疗伤'), JSON_OBJECT('base',100), 680, 1),
  (89002, 'AS_SPIRIT_REPLENISH_PILL_RECIPE', 'ALCHEMY',  '炼制飞升灵元丹', 10, JSON_ARRAY('炼丹','飞升','回灵'), JSON_OBJECT('base',100), 660, 1),
  (89003, 'AS_DAO_INSIGHT_PILL_RECIPE',      'ALCHEMY',  '炼制飞升悟道丹', 10, JSON_ARRAY('炼丹','飞升','修为'), JSON_OBJECT('base',100), 820, 1),
  (89004, 'AS_BREAKTHROUGH_PILL_RECIPE',     'ALCHEMY',  '炼制飞升破境丹', 10, JSON_ARRAY('炼丹','飞升','突破'), JSON_OBJECT('base',100), 900, 1),
  (89005, 'AS_IMMORTAL_BLADE_RECIPE',        'ARTIFACT', '炼制飞升剑',     10, JSON_ARRAY('炼器','飞升','武器'), JSON_OBJECT('base',100), 840, 1)
ON DUPLICATE KEY UPDATE profession_code=VALUES(profession_code), name=VALUES(name), min_level=VALUES(min_level), usage_tags_json=VALUES(usage_tags_json), success_rate_json=VALUES(success_rate_json), profession_exp=VALUES(profession_exp), enabled=VALUES(enabled);

INSERT INTO recipe_input (id, recipe_id, item_template_id, quantity) VALUES
  (8900100001, 89001, 74011, 3),
  (8900200001, 89002, 74011, 2), (8900200002, 89002, 74012, 2),
  (8900300001, 89003, 74014, 1), (8900300002, 89003, 74011, 3),
  (8900400001, 89004, 72013, 2), (8900400002, 89004, 72014, 1),
  (8900500001, 89005, 74013, 5)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

INSERT INTO recipe_output (id, recipe_id, item_template_id, quantity) VALUES
  (8910100001, 89001, 74201, 1),
  (8910200001, 89002, 74202, 1),
  (8910300001, 89003, 74203, 1),
  (8910400001, 89004, 65001, 1),
  (8910500001, 89005, 74101, 1)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

UPDATE breakthrough_requirement SET status='ACTIVE' WHERE source_realm='TRIBULATION' AND item_template_id=65001;
