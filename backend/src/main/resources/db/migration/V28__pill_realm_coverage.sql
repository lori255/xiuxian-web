-- V28 扩充丹药产出：补齐金丹缺失的疗伤丹，以及元婴(NASCHANT_SOUL)整段空白的疗伤/回灵/修为/渡劫丹。
-- 仅使用现有 ItemEffectType（HEAL_HP / RESTORE_MP / ADD_EXP / REDUCE_PILL_TOXIN），无需改代码。
-- HEAL_HP / RESTORE_MP 的 value 为「占当前上限的百分比」，与既有丹药口径一致。
-- 每种新丹药挂炼丹配方(recipe_template) + 宗门商店(sect_shop_item) 两条获取途径。

-- 1) 新增丹药模板（ID 6030 起，避开既有 6001-6029 与装备 6101+）
INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    -- 金丹疗伤（此前金丹仅有补灵/修为丹，缺疗伤）
    (6030, 'CORE_REVIVE_PILL', '丹元回春丹', 'PILL', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 60), JSON_OBJECT('type', 'RESTORE_MP', 'value', 30))), '金丹照影台炼丹、宗门商店', '以丹光碎片温养的回春丹，可快速补回金丹斗法损耗的气血。', 1),
    -- 金丹突破
    (6031, 'CORE_BREAKTHROUGH_PILL', '金丹破境丹', 'PILL', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'ADD_EXP', 'value', 320), JSON_OBJECT('type', 'RESTORE_MP', 'value', 100))), '金丹照影台炼丹、宗门商店', '凝聚丹光助推冲关的丹药，金丹后段突破前服用。', 1),
    -- 金丹化丹毒（更强）
    (6032, 'JADE_DETOX_PILL', '玉清化丹丸', 'PILL', 'RARE', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'REDUCE_PILL_TOXIN', 'value', 3))), '金丹照影台炼丹、宗门商店', '药性温润，可一次化解多层累积丹毒。', 1),
    -- 元婴疗伤
    (6033, 'NASCENT_REVIVE_PILL', '元婴养魂丹', 'PILL', 'LEGENDARY', 'NASCHANT_SOUL', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 70), JSON_OBJECT('type', 'RESTORE_MP', 'value', 40))), '虚渊秘藏炼丹、宗门商店', '以星陨灵材炼成的养魂丹，能修补元婴受创后的本体气血。', 1),
    -- 元婴回灵/修为
    (6034, 'NASCENT_SPIRIT_PILL', '元婴凝神丹', 'PILL', 'EPIC', 'NASCHANT_SOUL', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 90), JSON_OBJECT('type', 'ADD_EXP', 'value', 260))), '虚渊秘藏炼丹、宗门商店', '凝神聚识的丹药，补足元婴神识消耗并稳推修为。', 1),
    -- 元婴悟道（纯修为）
    (6035, 'STARSOUL_INSIGHT_PILL', '星魂悟道丹', 'PILL', 'EPIC', 'NASCHANT_SOUL', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'ADD_EXP', 'value', 400))), '星陨遗藏炼丹、宗门商店', '借星辰之力开悟的丹药，可观地推动元婴修为。', 1),
    -- 元婴渡劫
    (6036, 'NASCENT_TRIBULATION_PILL', '元婴渡劫丹', 'PILL', 'LEGENDARY', 'NASCHANT_SOUL', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'ADD_EXP', 'value', 520), JSON_OBJECT('type', 'RESTORE_MP', 'value', 120))), '虚渊秘藏炼丹、宗门商店', '渡劫前凝聚天地灵机的至宝丹药，助元婴冲击更高境界。', 1);

-- 2) 炼丹配方（recipe_template，ID 12139 起，接续 V27 的 12138）
INSERT INTO recipe_template (id, code, profession_code, name, min_level, input_json, output_json, usage_tags_json, success_rate_json, enabled)
VALUES
    (12139, 'CORE_REVIVE_PILL_RECIPE', 'ALCHEMY', '炼制丹元回春丹', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 3)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_REVIVE_PILL', 'quantity', 1)), 'professionExp', 80),
        JSON_ARRAY('炼丹', '金丹疗伤', '坊市流通'),
        JSON_OBJECT('base', 100), 1),
    (12140, 'CORE_BREAKTHROUGH_PILL_RECIPE', 'ALCHEMY', '炼制金丹破境丹', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 3), JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_BREAKTHROUGH_PILL', 'quantity', 1)), 'professionExp', 92),
        JSON_ARRAY('炼丹', '突破准备', '金丹'),
        JSON_OBJECT('base', 100), 1),
    (12141, 'JADE_DETOX_PILL_RECIPE', 'ALCHEMY', '炼制玉清化丹丸', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 4), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'JADE_DETOX_PILL', 'quantity', 1)), 'professionExp', 70),
        JSON_ARRAY('炼丹', '化解丹毒', '金丹'),
        JSON_OBJECT('base', 100), 1),
    (12142, 'NASCENT_REVIVE_PILL_RECIPE', 'ALCHEMY', '炼制元婴养魂丹', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 4), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 5)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_REVIVE_PILL', 'quantity', 1)), 'professionExp', 150),
        JSON_ARRAY('炼丹', '元婴疗伤', '坊市流通'),
        JSON_OBJECT('base', 100), 1),
    (12143, 'NASCENT_SPIRIT_PILL_RECIPE', 'ALCHEMY', '炼制元婴凝神丹', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 4), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 3)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_SPIRIT_PILL', 'quantity', 1)), 'professionExp', 150),
        JSON_ARRAY('炼丹', '元婴回灵', '坊市流通'),
        JSON_OBJECT('base', 100), 1),
    (12144, 'STARSOUL_INSIGHT_PILL_RECIPE', 'ALCHEMY', '炼制星魂悟道丹', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 5), JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 3)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'STARSOUL_INSIGHT_PILL', 'quantity', 1)), 'professionExp', 158),
        JSON_ARRAY('炼丹', '元婴修为', '坊市流通'),
        JSON_OBJECT('base', 100), 1),
    (12145, 'NASCENT_TRIBULATION_PILL_RECIPE', 'ALCHEMY', '炼制元婴渡劫丹', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 6), JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 3)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_TRIBULATION_PILL', 'quantity', 1)), 'professionExp', 165),
        JSON_ARRAY('炼丹', '突破准备', '元婴'),
        JSON_OBJECT('base', 100), 1);

-- 3) 宗门商店（sect_shop_item，ID 9315 起，接续 V27 的 9314）
INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9315, 3, 6030, 140, 3, 1),   -- 丹元回春丹
    (9316, 3, 6031, 220, 2, 1),   -- 金丹破境丹
    (9317, 3, 6032, 110, 3, 1),   -- 玉清化丹丸
    (9318, 4, 6033, 280, 2, 1),   -- 元婴养魂丹
    (9319, 4, 6034, 240, 2, 1),   -- 元婴凝神丹
    (9320, 4, 6035, 300, 2, 1),   -- 星魂悟道丹
    (9321, 4, 6036, 420, 1, 1);   -- 元婴渡劫丹
