-- V27 补齐装备「槽位 × 境界」覆盖断档：
--   鞋履延伸到筑基/金丹、护甲延伸到金丹、并补齐元婴(NASCHANT_SOUL) LEGENDARY 全套。
-- 每件新装备至少挂两条获取途径：炼器/制符配方(recipe_template) + 宗门商店(sect_shop_item)。
-- 全部为新增数据，不改动既有装备与玩家背包行。

-- 1) 新增装备模板（ID 6121 起，避开既有 6101-6120）
INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    -- 鞋履：筑基
    (6121, 'EMBERSTRIDE_BOOTS', '炎纹战靴', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'BOOTS', 'hp', 30, 'defense', 4, 'mp', 6), '炎荒外缘、炼器台锻造、宗门商店', '以炎骨片与黑铁锻成的战靴，能在筑基期热砂地面稳住下盘。', 1),
    (6122, 'GALE_STEP_BOOTS', '疾风踏靴', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'BOOTS', 'hp', 22, 'mp', 12, 'defense', 3), '试剑卷宗、炼器台锻造', '轻量化的筑基法靴，牺牲护甲换取更顺的灵力步法。', 1),
    -- 鞋履：金丹
    (6123, 'CORE_TREAD_BOOTS', '丹纹云靴', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'BOOTS', 'hp', 40, 'defense', 5, 'mp', 10), '丹光照影线索、炼器台锻造、宗门商店', '以丹光碎片贴合云纹炼成的法靴，能让金丹初期灵压随步法均匀外放。', 1),
    -- 护甲：金丹
    (6124, 'CORE_GUARD_ARMOR', '丹光重铠', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'ARMOR', 'hp', 48, 'defense', 9, 'attack', 2), '丹光照影线索、炼器台锻造、宗门商店', '以丹光碎片与焦骨甲片重锻的重铠，能扛住金丹斗法的高压爆发。', 1),
    (6125, 'CORE_FLOW_ROBE', '丹纹法袍', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'ARMOR', 'hp', 40, 'mp', 14, 'defense', 6), '丹纹回廊、制符台调纹', '绣入丹纹的金丹法袍，护体之余还能温养灵力回潮。', 1),
    -- 元婴 LEGENDARY 全套
    (6126, 'NASCENT_VOID_BLADE', '元婴·虚渊剑', 'EQUIPMENT', 'LEGENDARY', 'NASCHANT_SOUL', JSON_OBJECT('slot', 'WEAPON', 'attack', 28, 'mp', 24), '虚渊秘藏、炼器台锻造、宗门商店', '元婴修士以神识淬炼的本命剑，剑芒可引动一线虚渊之力。', 1),
    (6127, 'NASCENT_STAR_ARMOR', '元婴·星陨重铠', 'EQUIPMENT', 'LEGENDARY', 'NASCHANT_SOUL', JSON_OBJECT('slot', 'ARMOR', 'hp', 60, 'defense', 12, 'attack', 3), '星陨遗藏、炼器台锻造、宗门商店', '以星陨铁与元婴神识共炼的重铠，能护住元婴出窍时的本体。', 1),
    (6128, 'NASCENT_SOUL_CHARM', '元婴·神魂符', 'EQUIPMENT', 'LEGENDARY', 'NASCHANT_SOUL', JSON_OBJECT('slot', 'TALISMAN', 'mp', 40, 'defense', 6, 'attack', 4), '神魂秘录、制符台绘制、宗门商店', '封入元婴神识回响的护符，能在元婴受创时稳住魂体。', 1),
    (6129, 'NASCENT_STARTREAD_BOOTS', '元婴·踏星靴', 'EQUIPMENT', 'LEGENDARY', 'NASCHANT_SOUL', JSON_OBJECT('slot', 'BOOTS', 'hp', 50, 'defense', 7, 'mp', 14), '星陨遗藏、炼器台锻造、宗门商店', '踏星而行的元婴法靴，可借星辰之力短距离游移。', 1),
    -- 元婴 EPIC 过渡武器（成套前的替代选择）
    (6130, 'NASCENT_THUNDER_SPEAR', '元婴·惊雷枪', 'EQUIPMENT', 'EPIC', 'NASCHANT_SOUL', JSON_OBJECT('slot', 'WEAPON', 'attack', 24, 'mp', 20), '雷劫余烬、炼器台锻造', '收束雷劫余烬铸成的长枪，适合刚入元婴时过渡使用。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
    description = VALUES(description),
    enabled = VALUES(enabled);

-- 2) 炼器/制符配方（recipe_template，ID 12201 起，避开 V7 的 12129-12130 与 V28 的 12139-12145）
INSERT INTO recipe_template (id, code, profession_code, name, min_level, input_json, output_json, usage_tags_json, success_rate_json, enabled)
VALUES
    (12201, 'EMBERSTRIDE_BOOTS_RECIPE', 'ARTIFACT', '锻造炎纹战靴', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 3), JSON_OBJECT('code', 'WOLF_FANG', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'EMBERSTRIDE_BOOTS', 'quantity', 1)), 'professionExp', 40),
        JSON_ARRAY('炼器', '筑基装备', '鞋履'),
        JSON_OBJECT('base', 100), 1),
    (12202, 'GALE_STEP_BOOTS_RECIPE', 'ARTIFACT', '锻造疾风踏靴', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 3)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'GALE_STEP_BOOTS', 'quantity', 1)), 'professionExp', 40),
        JSON_ARRAY('炼器', '筑基装备', '鞋履'),
        JSON_OBJECT('base', 100), 1),
    (12203, 'CORE_TREAD_BOOTS_RECIPE', 'ARTIFACT', '锻造丹纹云靴', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 3), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 4)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_TREAD_BOOTS', 'quantity', 1)), 'professionExp', 88),
        JSON_ARRAY('炼器', '金丹装备', '鞋履'),
        JSON_OBJECT('base', 100), 1),
    (12204, 'CORE_GUARD_ARMOR_RECIPE', 'ARTIFACT', '重锻丹光重铠', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 4), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 5)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_GUARD_ARMOR', 'quantity', 1)), 'professionExp', 92),
        JSON_ARRAY('炼器', '金丹装备', '护甲'),
        JSON_OBJECT('base', 100), 1),
    (12205, 'CORE_FLOW_ROBE_RECIPE', 'TALISMAN', '缝绣丹纹法袍', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 3), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 3)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_FLOW_ROBE', 'quantity', 1)), 'professionExp', 90),
        JSON_ARRAY('制符', '金丹装备', '护甲'),
        JSON_OBJECT('base', 100), 1),
    (12206, 'NASCENT_VOID_BLADE_RECIPE', 'ARTIFACT', '淬炼元婴·虚渊剑', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 6), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 6)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_VOID_BLADE', 'quantity', 1)), 'professionExp', 150),
        JSON_ARRAY('炼器', '元婴装备', '武器'),
        JSON_OBJECT('base', 100), 1),
    (12207, 'NASCENT_STAR_ARMOR_RECIPE', 'ARTIFACT', '重锻元婴·星陨重铠', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 6), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 8)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_STAR_ARMOR', 'quantity', 1)), 'professionExp', 155),
        JSON_ARRAY('炼器', '元婴装备', '护甲'),
        JSON_OBJECT('base', 100), 1),
    (12208, 'NASCENT_SOUL_CHARM_RECIPE', 'TALISMAN', '绘制元婴·神魂符', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 5), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 5)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_SOUL_CHARM', 'quantity', 1)), 'professionExp', 150),
        JSON_ARRAY('制符', '元婴装备', '护符'),
        JSON_OBJECT('base', 100), 1),
    (12209, 'NASCENT_STARTREAD_BOOTS_RECIPE', 'ARTIFACT', '锻造元婴·踏星靴', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 5), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 6)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_STARTREAD_BOOTS', 'quantity', 1)), 'professionExp', 148),
        JSON_ARRAY('炼器', '元婴装备', '鞋履'),
        JSON_OBJECT('base', 100), 1),
    (12210, 'NASCENT_THUNDER_SPEAR_RECIPE', 'ARTIFACT', '铸炼元婴·惊雷枪', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 4), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 5)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_THUNDER_SPEAR', 'quantity', 1)), 'professionExp', 130),
        JSON_ARRAY('炼器', '元婴装备', '武器'),
        JSON_OBJECT('base', 100), 1)
ON DUPLICATE KEY UPDATE
    code = VALUES(code),
    profession_code = VALUES(profession_code),
    name = VALUES(name),
    min_level = VALUES(min_level),
    input_json = VALUES(input_json),
    output_json = VALUES(output_json),
    usage_tags_json = VALUES(usage_tags_json),
    success_rate_json = VALUES(success_rate_json),
    enabled = VALUES(enabled);

-- 3) 宗门商店（sect_shop_item，ID 9308 起）
INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9308, 2, 6121, 180, 1, 1),   -- 炎纹战靴
    (9309, 3, 6123, 360, 1, 1),   -- 丹纹云靴
    (9310, 3, 6124, 400, 1, 1),   -- 丹光重铠
    (9311, 4, 6126, 720, 1, 1),   -- 元婴·虚渊剑
    (9312, 4, 6127, 760, 1, 1),   -- 元婴·星陨重铠
    (9313, 4, 6128, 700, 1, 1),   -- 元婴·神魂符
    (9314, 4, 6129, 700, 1, 1)    -- 元婴·踏星靴
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);
