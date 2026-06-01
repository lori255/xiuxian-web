INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7043,
        'RUINS_CORE_LIGHT_FILAMENT',
        2005,
        '丹光细缕',
        'GATHER',
        '断碑深处有几缕金色丹光沿着裂纹流动，灵压不强，却会牵动初成金丹的气机。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'COLLECT_FILAMENT', 'label', '收拢丹光细缕', 'risk', 26, 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1)))),
            JSON_OBJECT('code', 'STEADY_BREATH', 'label', '先稳住灵压', 'risk', 12, 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 38))
        ),
        8,
        1
    ),
    (
        7044,
        'RUINS_CORE_PRESSURE_TRACE',
        2005,
        '金影压痕',
        'RISK',
        '照影台外围的石阶上压着一圈浅浅金痕，像是丹光照影曾在此试探过来人灵压。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'WITHSTAND_TRACE', 'label', '硬接压痕试炼', 'risk', 44, 'reward', JSON_OBJECT('exp', 260, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PRESSURE_PILL', 'quantity', 1)))),
            JSON_OBJECT('code', 'READ_PRESSURE_FLOW', 'label', '读出灵压走向', 'risk', 18, 'reward', JSON_OBJECT('exp', 185, 'spiritStone', 54))
        ),
        6,
        1
    ),
    (
        7045,
        'RUINS_DAIS_SWORD_MARK',
        2005,
        '台边剑痕',
        'CHANCE',
        '照影台边缘有一道新近浮出的剑痕，丹光和残碑剑意在裂口处彼此牵引。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'TRACE_SWORD_MARK', 'label', '循剑痕引光', 'risk', 32, 'reward', JSON_OBJECT('exp', 220, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1)))),
            JSON_OBJECT('code', 'COPY_DAIS_MARK', 'label', '临摹台边纹路', 'risk', 10, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
        ),
        5,
        1
    )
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
    (8035, 'CORE_LIGHT_PATHFINDER', '照影寻纹', 'EPIC', JSON_OBJECT('mp', 16, 'attack', 2, 'defense', 1), '在断碑遗迹追索照影台外围丹光', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8135, 'CORE_LIGHT_RUINS_ROUTE', '照影寻纹', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 2, 'detail', JSON_OBJECT('regionId', '2005', 'success', 'true', 'rewardItem', 'CORE_LIGHT_FRAGMENT')), JSON_OBJECT('exp', 340, 'spiritStone', 92, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_LIGHT_PATHFINDER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
