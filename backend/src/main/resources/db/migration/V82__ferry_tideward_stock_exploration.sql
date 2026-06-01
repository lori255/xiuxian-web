INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7051,
        'FERRY_TIDEWARD_STOCK',
        2006,
        '避潮药篓',
        'MERCHANT',
        '渡口药篓刚从水路卸下，几瓶避潮丹被单独压在油纸下，船夫正按潮位高低调整价钱。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CHECK_TIDEWARD_STOCK', 'label', '核对避潮药数', 'risk', 0, 'reward', JSON_OBJECT('exp', 82, 'spiritStone', 20)),
            JSON_OBJECT('code', 'BUY_TIDEWARD_PILL', 'label', '购入一枚避潮丹', 'costSpiritStone', 46, 'risk', 0, 'reward', JSON_OBJECT('exp', 96, 'items', JSON_ARRAY(JSON_OBJECT('code', 'TIDEWARD_PILL', 'quantity', 1))))
        ),
        6,
        1
    )
ON DUPLICATE KEY UPDATE
    code = VALUES(code),
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8051, 'TIDEWARD_STOCKER', '避潮备药', 'UNCOMMON', JSON_OBJECT('mp', 8, 'defense', 1), '在清溪渡口购入避潮丹', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (
        8151,
        'FERRY_TIDEWARD_STOCKED',
        '避潮备药',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'FERRY_TIDEWARD_STOCK', 'choice', 'BUY_TIDEWARD_PILL', 'rewardItem', 'TIDEWARD_PILL', 'success', 'true')),
        JSON_OBJECT('exp', 170, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))),
        'TIDEWARD_STOCKER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
