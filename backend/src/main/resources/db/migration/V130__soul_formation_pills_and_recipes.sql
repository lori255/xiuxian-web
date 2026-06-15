-- 后期内容大扩展 Phase 1 · 化神纵切 Task4+5：化神丹药 + 突破丹激活 + 副业配方闭环。
-- 丹药效果 effect_rule(USABLE_ITEM)。配方 recipe_template+recipe_input+recipe_output。
-- 破境丹(60001)配方用元婴可达材料(VOID_SOUL_CRYSTAL/SPIRIT_HERB)，§12.3 突破料须 breaking-from 境界可达；并转 status=ACTIVE。
-- ID：pill item 64201-64203；effect_rule 7400..642xx / 7400..60001；recipe 84001-84005。

-- ============ 1) 化神丹药 ============
INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (64201, 'SF_SOUL_MEND_PILL',         '化神养魂丹', 'PILL', 'LEGENDARY', 'SOUL_FORMATION', '温养化神法身气血的灵丹，斗法后速回。', 1),
  (64202, 'SF_SPIRIT_REPLENISH_PILL',  '化神灵元丹', 'PILL', 'EPIC',      'SOUL_FORMATION', '补益神识灵海的丹药，回复灵力。', 1),
  (64203, 'SF_DHARMA_INSIGHT_PILL',    '化神悟道丹', 'PILL', 'LEGENDARY', 'SOUL_FORMATION', '凝聚法则感悟的丹药，服后修为大进。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled) VALUES
  (7400000000000064201, 'ITEM', 64201, 'SF_SOUL_MEND_PILL',        '化神养魂丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000064202, 'ITEM', 64202, 'SF_SPIRIT_REPLENISH_PILL', '化神灵元丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000064203, 'ITEM', 64203, 'SF_DHARMA_INSIGHT_PILL',   '化神悟道丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1),
  (7400000000000060001, 'ITEM', 60001, 'SOUL_FORMATION_BREAKTHROUGH_PILL', '化神破境丹 使用效果', 'USABLE_ITEM', 'APPLY_ALL', 0, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), effect_scope=VALUES(effect_scope), enabled=VALUES(enabled);

INSERT INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, percent_value, priority, enabled) VALUES
  (7500000000000064201, 7400000000000064201, 'HEAL_HP',     NULL, 'PERCENT', NULL, 70, 101, 1),
  (7500000000000064202, 7400000000000064202, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 60, 101, 1),
  (7500000000000064203, 7400000000000064203, 'ADD_EXP',     NULL, 'FLAT',    900,  NULL, 101, 1),
  -- 突破丹：助推冲关（修为 + 满灵力）
  (7500000000000060001, 7400000000000060001, 'ADD_EXP',     NULL, 'FLAT',    600,  NULL, 101, 1),
  (7500000000000060002, 7400000000000060001, 'RESTORE_MP',  NULL, 'PERCENT', NULL, 100, 102, 1)
ON DUPLICATE KEY UPDATE effect_type=VALUES(effect_type), stat_key=VALUES(stat_key), value_type=VALUES(value_type), value_amount=VALUES(value_amount), percent_value=VALUES(percent_value), priority=VALUES(priority), enabled=VALUES(enabled);

-- ============ 2) 配方（炼丹/炼器）============
INSERT INTO recipe_template (id, code, profession_code, name, min_level, usage_tags_json, success_rate_json, profession_exp, enabled) VALUES
  (84001, 'SF_SOUL_MEND_PILL_RECIPE',        'ALCHEMY',  '炼制化神养魂丹', 6, JSON_ARRAY('炼丹','化神','疗伤'),   JSON_OBJECT('base',100), 220, 1),
  (84002, 'SF_SPIRIT_REPLENISH_PILL_RECIPE', 'ALCHEMY',  '炼制化神灵元丹', 6, JSON_ARRAY('炼丹','化神','回灵'),   JSON_OBJECT('base',100), 200, 1),
  (84003, 'SF_DHARMA_INSIGHT_PILL_RECIPE',   'ALCHEMY',  '炼制化神悟道丹', 7, JSON_ARRAY('炼丹','化神','修为'),   JSON_OBJECT('base',100), 280, 1),
  (84004, 'SF_BREAKTHROUGH_PILL_RECIPE',     'ALCHEMY',  '炼制化神破境丹', 6, JSON_ARRAY('炼丹','化神','突破'),   JSON_OBJECT('base',100), 320, 1),
  (84005, 'SF_DHARMA_BLADE_RECIPE',          'ARTIFACT', '炼制法天剑',     7, JSON_ARRAY('炼器','化神','武器'),   JSON_OBJECT('base',100), 300, 1)
ON DUPLICATE KEY UPDATE profession_code=VALUES(profession_code), name=VALUES(name), min_level=VALUES(min_level), usage_tags_json=VALUES(usage_tags_json), success_rate_json=VALUES(success_rate_json), profession_exp=VALUES(profession_exp), enabled=VALUES(enabled);

-- 配方输入（化神料炼化神物；破境丹用元婴可达料 6048 VOID_SOUL_CRYSTAL / 6003 SPIRIT_HERB）
INSERT INTO recipe_input (id, recipe_id, item_template_id, quantity) VALUES
  (8400100001, 84001, 64011, 3),
  (8400200001, 84002, 64011, 2), (8400200002, 84002, 64012, 2),
  (8400300001, 84003, 64014, 1), (8400300002, 84003, 64011, 3),
  (8400400001, 84004, 6048, 2),  (8400400002, 84004, 6003, 6),
  (8400500001, 84005, 64013, 5)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

-- 配方产出
INSERT INTO recipe_output (id, recipe_id, item_template_id, quantity) VALUES
  (8410100001, 84001, 64201, 1),
  (8410200001, 84002, 64202, 1),
  (8410300001, 84003, 64203, 1),
  (8410400001, 84004, 60001, 1),
  (8410500001, 84005, 64101, 1)
ON DUPLICATE KEY UPDATE recipe_id=VALUES(recipe_id), item_template_id=VALUES(item_template_id), quantity=VALUES(quantity);

-- ============ 3) 激活化神突破链：突破料转 ACTIVE（占位转实，前提：60001 经 84004 配方可达）============
UPDATE breakthrough_requirement SET status='ACTIVE' WHERE source_realm='NASCHANT_SOUL' AND item_template_id=60001;
