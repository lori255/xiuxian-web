INSERT INTO skill (id, code, name, type, path_type, element, damage, mp_cost, cooldown, realm_required, passive_effect_json, upgrade_cost_json, enabled, description)
VALUES
    (1014, 'WATER_NEEDLE', '水针术', 'ATTACK', 'COMBAT', 'WATER', 42, 14, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 190, 'learnSpiritStone', 48, 'upgradeExpBase', 118, 'upgradeSpiritStoneBase', 32), 1, '将水灵压成细针，适合在渡口、水泽和湿地战斗中稳定破防。'),
    (1015, 'CRACK_STONE_STRIKE', '裂石击', 'ATTACK', 'COMBAT', 'EARTH', 50, 18, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 240, 'learnSpiritStone', 62, 'upgradeExpBase', 138, 'upgradeSpiritStoneBase', 38), 1, '以土行灵力震开护体气机，常见于矿脉守卫与体修过渡招式。')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    path_type = VALUES(path_type),
    element = VALUES(element),
    damage = VALUES(damage),
    mp_cost = VALUES(mp_cost),
    cooldown = VALUES(cooldown),
    realm_required = VALUES(realm_required),
    passive_effect_json = VALUES(passive_effect_json),
    upgrade_cost_json = VALUES(upgrade_cost_json),
    enabled = VALUES(enabled),
    description = VALUES(description);

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds)
VALUES
    (3009, 'TIDE_BOAT_RAIDER', '潮舟劫修', 'ELITE', 'QI_REFINING', 5, 175, 85, 25, 11, JSON_ARRAY('WATER_NEEDLE', 'WATER_SHIELD'), JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'default', 'action', 'WATER_NEEDLE'))), JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 20, 'max', 45), JSON_OBJECT('item', 'BRINE_SPIRIT_INK', 'chance', 0.30), JSON_OBJECT('item', 'WATER_SPIRIT_SHELL', 'chance', 0.28)), '清溪水路上的低阶劫修，专挑载着药篓和矿样的小舟下手。', '潮舟劫修踏着湿木板逼近，袖中水针已经凝成一线。', '劫修被水浪拍回船舱，散落出几瓶咸灵墨。', '劫修借潮势逼退你，拖着小舟没入雾湾。', 720),
    (3010, 'VEIN_STONE_STALKER', '脉石潜伏者', 'GUARDIAN', 'QI_REFINING', 7, 240, 90, 30, 20, JSON_ARRAY('CRACK_STONE_STRIKE', 'EARTH_GUARD'), JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'default', 'action', 'CRACK_STONE_STRIKE'))), JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 35, 'max', 70), JSON_OBJECT('item', 'IRON_VEIN_CORE', 'chance', 0.22), JSON_OBJECT('item', 'BLACK_IRON_ORE', 'chance', 0.40), JSON_OBJECT('item', 'VEIN_GUARD_BRACER', 'chance', 0.08)), '矿脉深处被地气养出的石质灵物，会沿着脉纹伏击惊动矿心的人。', '脉石潜伏者从矿壁里剥落出来，掌心裂纹亮起暗金光。', '潜伏者碎成一地石屑，核心里还残留温热地气。', '裂石劲穿过护体灵光，震得你脚下矿砂四散。', 1200)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    npc_type = VALUES(npc_type),
    realm = VALUES(realm),
    realm_level = VALUES(realm_level),
    max_hp = VALUES(max_hp),
    max_mp = VALUES(max_mp),
    attack = VALUES(attack),
    defense = VALUES(defense),
    skills_json = VALUES(skills_json),
    decision_tree_json = VALUES(decision_tree_json),
    drop_table_json = VALUES(drop_table_json),
    profile_text = VALUES(profile_text),
    opening_line = VALUES(opening_line),
    defeat_line = VALUES(defeat_line),
    victory_line = VALUES(victory_line),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO npc_spawn (id, template_id, region_id, max_count, respawn_seconds)
VALUES
    (4010, 3009, 2006, 3, 720),
    (4011, 3010, 2007, 2, 1200)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id),
    region_id = VALUES(region_id),
    max_count = VALUES(max_count),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, reward_json, enabled)
VALUES
    (5009, 'DAILY_FERRY_MINE_BATTLE', '清剿一次渡矿敌踪', 'BATTLE', 1, JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6019, 'BRINE_SPIRIT_INK', '咸灵墨', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '清溪渡口、潮舟劫修、制符配方', '以水灵贝粉和渡口咸潮调成的灵墨，适合绘制水系护符和补给标记。', 1),
    (6020, 'IRON_VEIN_CORE', '铁脉心', 'MATERIAL', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '黑石矿脉、脉石潜伏者', '矿脉深处偶尔凝成的铁色核心，可用于稳固低阶护具。', 1),
    (6021, 'TIDEWARD_PILL', '避潮丹', 'PILL', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 35), JSON_OBJECT('type', 'RESTORE_MP', 'value', 45))), '炼丹、清溪渡口、宗门商店', '以咸灵墨和水灵贝调和的小丹，适合水路探索或战后调息。', 1),
    (6110, 'VEIN_GUARD_BRACER', '护脉腕甲', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'ARMOR', 'hp', 16, 'mp', 6, 'defense', 3), '黑石矿脉、炼器配方、宗门商店', '以铁脉心和脉纹石砂锻成的护腕，能缓冲矿脉震劲。', 1)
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
    (12113, 'BRINE_SPIRIT_INK_RECIPE', 'TALISMAN', '调制咸灵墨', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)), 'professionExp', 18),
        JSON_ARRAY('渡口补给', '符墨材料', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12114, 'TIDEWARD_PILL_RECIPE', 'ALCHEMY', '炼制避潮丹', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'TIDEWARD_PILL', 'quantity', 1)), 'professionExp', 26),
        JSON_ARRAY('水路探索', '战后调息', '渡口补给'),
        JSON_OBJECT('base', 100),
        1),
    (12115, 'VEIN_GUARD_BRACER_RECIPE', 'ARTIFACT', '锻造护脉腕甲', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 2), JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'VEIN_GUARD_BRACER', 'quantity', 1)), 'professionExp', 30),
        JSON_ARRAY('炼器', '矿脉材料', '护具'),
        JSON_OBJECT('base', 100),
        1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    profession_code = VALUES(profession_code),
    min_level = VALUES(min_level),
    input_json = VALUES(input_json),
    output_json = VALUES(output_json),
    usage_tags_json = VALUES(usage_tags_json),
    success_rate_json = VALUES(success_rate_json),
    enabled = VALUES(enabled);

INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (7033, 'FERRY_WET_DECK', 2006, '湿甲木板', 'TRAP', '渡口木板常年湿滑，脚下稍不留神就会滑入水中。', JSON_ARRAY(
        JSON_OBJECT('code', 'STABILIZE_STEP', 'label', '稳住脚步', 'risk', 8, 'reward', JSON_OBJECT('exp', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
        JSON_OBJECT('code', 'USE_WIND', 'label', '借风跃过', 'risk', 14, 'reward', JSON_OBJECT('exp', 85, 'spiritStone', 20))
    ), 10, 1),
    (7034, 'FERRY_CARGO_CHECK', 2006, '渡口货栈', 'MERCHANT', '货栈里堆着药篓和矿样，掌柜正在清点能换多少灵石。', JSON_ARRAY(
        JSON_OBJECT('code', 'CHECK_SACKS', 'label', '清点药篓', 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)), 'spiritStone', 8)),
        JSON_OBJECT('code', 'ASK_GUILD', 'label', '询问宗门价目', 'risk', 0, 'reward', JSON_OBJECT('exp', 60, 'spiritStone', 14))
    ), 8, 1),
    (7035, 'MINE_GAS_SEEP', 2007, '矿气渗口', 'RISK', '黑石矿脉里有一处冒着细碎矿气的裂口，适合采样也适合试手。', JSON_ARRAY(
        JSON_OBJECT('code', 'SAMPLE_GAS', 'label', '采集矿气样', 'risk', 18, 'reward', JSON_OBJECT('exp', 100, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1)))),
        JSON_OBJECT('code', 'CAUTIOUS_LOOK', 'label', '先观察裂口', 'risk', 4, 'reward', JSON_OBJECT('exp', 55, 'spiritStone', 18))
    ), 12, 1),
    (7036, 'MINE_SUPPLY_HEAP', 2007, '矿边补给堆', 'GATHER', '采矿营旁边堆着拆开的药包、石砂和坏掉的护腕。', JSON_ARRAY(
        JSON_OBJECT('code', 'SORT_SUPPLIES', 'label', '整理补给堆', 'risk', 6, 'reward', JSON_OBJECT('exp', 75, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1)))),
        JSON_OBJECT('code', 'TAKE_MEDICINE', 'label', '带走药包', 'risk', 2, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'TIDEWARD_PILL', 'quantity', 1))))
    ), 10, 1),
    (7037, 'MINE_EARTH_SPIKE', 2007, '石脉突刺', 'TRAP', '矿脉边缘的地气突然上涌，地面裂出数道锋利石刺。', JSON_ARRAY(
        JSON_OBJECT('code', 'DODGE_SPIKES', 'label', '闪避石刺', 'risk', 20, 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 28)),
        JSON_OBJECT('code', 'BREAK_SPIKES', 'label', '斩断石刺', 'risk', 28, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))))
    ), 7, 1),
    (7038, 'MINE_OLD_INK_MARK', 2007, '旧墨印记', 'HIDDEN', '矿洞旧墙上留着一串磨损严重的宗门墨印，像是早年运送补给时的记号。', JSON_ARRAY(
        JSON_OBJECT('code', 'TRACE_ROUTE', 'label', '追溯补给路线', 'risk', 10, 'reward', JSON_OBJECT('exp', 95, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
        JSON_OBJECT('code', 'COPY_MARK', 'label', '临摹墨印', 'risk', 8, 'reward', JSON_OBJECT('exp', 80, 'spiritStone', 20))
    ), 5, 1)
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8021, 'TIDE_SHAPER', '潮路匠人', 'UNCOMMON', JSON_OBJECT('mp', 6, 'defense', 1), '完成渡口与水路补给相关事件', 1),
    (8022, 'VEIN_MARKER', '脉石标记者', 'RARE', JSON_OBJECT('defense', 3, 'hp', 8), '完成黑石矿脉相关事件', 1),
    (8023, 'TIDE_BLADE_CHECKER', '潮刃试手', 'UNCOMMON', JSON_OBJECT('attack', 1, 'mp', 6), '学会并使用水系过渡技能', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8121, 'FERRY_SUPPLY_ROUTE', '渡口补给', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 2, 'detail', JSON_OBJECT('regionId', '2006', 'success', 'true')), JSON_OBJECT('exp', 130, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'TIDE_SHAPER', 1),
    (8122, 'MINE_SUPPLY_ROUTE', '矿脉补给', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 2, 'detail', JSON_OBJECT('regionId', '2007', 'success', 'true')), JSON_OBJECT('exp', 150, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))), 'VEIN_MARKER', 1),
    (8123, 'WATER_NEEDLE_MASTERED', '潮刃成形', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1, 'detail', JSON_OBJECT('skillCode', 'WATER_NEEDLE')), JSON_OBJECT('exp', 95, 'spiritStone', 20), 'TIDE_BLADE_CHECKER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9009, 'SECT_TIDE_INK', '整理渡口咸墨', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 100, 'spiritStone', 20, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 28, 1),
    (9010, 'SECT_VEIN_CORE', '上交铁脉心', 'DONATE', JSON_OBJECT('spiritStone', 18), JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))), 42, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9110, 1, 6019, 48, 4, 1),
    (9111, 2, 6020, 130, 2, 1),
    (9112, 2, 6021, 96, 2, 1),
    (9113, 2, 6110, 150, 1, 1)
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);

INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10009, 'TIDE_INK_MIX_60M', '潮墨调制', 'FIELD', 60, JSON_OBJECT('spiritStone', 10), JSON_OBJECT('exp', 90, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'FIELD', 1),
    (10010, 'VEIN_CORE_FORGE_90M', '铁脉锻核', 'ARTIFACT', 90, JSON_OBJECT('spiritStone', 20), JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))), 'ARTIFACT', 1)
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
    (11109, 'SPIRIT_FIELD', 'TIDE_INK_MIX_60M', 2, 1),
    (11110, 'FORGING_BENCH', 'VEIN_CORE_FORGE_90M', 2, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);
