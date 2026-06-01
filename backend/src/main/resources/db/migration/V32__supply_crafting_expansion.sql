INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6015, 'WARM_JADE_DEW', '温玉露', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '灵田、清溪渡口、副业日常', '温和的玉色灵露，可调和丹性，是练气期补给配方的稳定辅材。', 1),
    (6016, 'STONE_VEIN_SAND', '脉纹石砂', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '黑石矿脉、炼器派遣', '从矿脉边角筛出的细砂，带有浅淡地脉纹路，适合炼制护符与修补法器。', 1),
    (6017, 'FIRE_CALM_POWDER', '伏火散', 'PILL', 'UNCOMMON', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 55), JSON_OBJECT('type', 'RESTORE_MP', 'value', 30))), '炎荒材料炼丹、宗门巡查', '以水灵贝压住火骨燥性的粉散，筑基修士进入炎荒前常备。', 1),
    (6018, 'VEIN_STABILIZING_PILL', '固脉丹', 'PILL', 'RARE', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 70), JSON_OBJECT('type', 'ADD_EXP', 'value', 120))), '副业炼丹、坊市求购', '稳住经脉的小丹，适合练气后段准备突破或秘境前调息。', 1),
    (6109, 'STREAM_JADE_CHARM', '溪玉符坠', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'TALISMAN', 'mp', 18, 'defense', 2), '清溪渡口、制符配方、宗门商店', '以水灵贝和脉纹石砂压成的护符，能让练气后段的灵力流转更稳。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO recipe_template (id, code, profession_code, name, min_level, input_json, output_json, usage_tags_json, success_rate_json, enabled)
VALUES
    (12108, 'WARM_JADE_DEW_RECIPE', 'ALCHEMY', '调制温玉露', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2), JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1)), 'professionExp', 14),
        JSON_ARRAY('补给调和', '灵露材料', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12109, 'VEIN_STABILIZING_PILL_RECIPE', 'ALCHEMY', '炼制固脉丹', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'VEIN_STABILIZING_PILL', 'quantity', 1)), 'professionExp', 28),
        JSON_ARRAY('突破准备', '经脉稳固', '秘境前调息'),
        JSON_OBJECT('base', 100),
        1),
    (12110, 'STREAM_JADE_CHARM_RECIPE', 'TALISMAN', '绘制溪玉符坠', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1), JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'STREAM_JADE_CHARM', 'quantity', 1)), 'professionExp', 26),
        JSON_ARRAY('探索护身', '水系调和', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12111, 'FIRE_CALM_POWDER_RECIPE', 'ALCHEMY', '炼制伏火散', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1), JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_CALM_POWDER', 'quantity', 1)), 'professionExp', 30),
        JSON_ARRAY('炎荒准备', '火骨材料', '筑基前护持'),
        JSON_OBJECT('base', 100),
        1),
    (12112, 'STONE_VEIN_SAND_RECIPE', 'ARTIFACT', '筛炼脉纹石砂', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 2)), 'professionExp', 20),
        JSON_ARRAY('炼器', '矿脉材料', '宗门采集'),
        JSON_OBJECT('base', 100),
        1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_level = VALUES(min_level),
    input_json = VALUES(input_json),
    output_json = VALUES(output_json),
    usage_tags_json = VALUES(usage_tags_json),
    success_rate_json = VALUES(success_rate_json),
    enabled = VALUES(enabled);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, reward_json, enabled)
VALUES
    (5008, 'DAILY_CRAFT_SUPPLY_2', '完成两次补给炼制', 'PROFESSION_CRAFT', 2, JSON_OBJECT('exp', 150, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8018, 'SUPPLY_ALCHEMIST', '备丹小成', 'UNCOMMON', JSON_OBJECT('mp', 9, 'defense', 1), '完成两次副业炼制', 1),
    (8019, 'VEIN_STEADY_HAND', '固脉匠手', 'RARE', JSON_OBJECT('mp', 12, 'hp', 10), '炼制固脉丹或溪玉符坠', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8118, 'PROFESSION_SUPPLY_2', '备丹成例', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 2), JSON_OBJECT('exp', 130, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1))), 'SUPPLY_ALCHEMIST', 1),
    (8119, 'VEIN_STEADY_CRAFT', '固脉成器', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'VEIN_STABILIZING_PILL_RECIPE')), JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))), 'VEIN_STEADY_HAND', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9007, 'SECT_SUPPLY_LEDGER', '清点炼制补给', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 120, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1))), 32, 1),
    (9008, 'SECT_VEIN_SAND_SAMPLE', '筛交脉纹石砂', 'DONATE', JSON_OBJECT('spiritStone', 24), JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))), 44, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9108, 1, 6015, 55, 4, 1),
    (9109, 2, 6109, 150, 1, 1)
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);

INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10007, 'SUPPLY_BREWING_75M', '补给温炼', 'FIELD', 75, JSON_OBJECT('spiritStone', 12), JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))), 'FIELD', 1),
    (10008, 'VEIN_SAND_SCREEN_100M', '石砂筛炼', 'ARTIFACT', 100, JSON_OBJECT('spiritStone', 24), JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 2))), 'ARTIFACT', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    duration_minutes = VALUES(duration_minutes),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    slot_type = VALUES(slot_type),
    enabled = VALUES(enabled);

INSERT INTO facility_task (id, facility_code, long_task_template_code, required_level, enabled)
VALUES
    (11107, 'SPIRIT_FIELD', 'SUPPLY_BREWING_75M', 2, 1),
    (11108, 'FORGING_BENCH', 'VEIN_SAND_SCREEN_100M', 2, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);
