INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8055,
        'TIDEWARD_BREWER',
        '避潮丹手',
        'UNCOMMON',
        JSON_OBJECT('mp', 8, 'hp', 6),
        '亲手炼制避潮丹',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (
        8155,
        'TIDEWARD_PILL_CRAFTED',
        '潮丹入炉',
        'PROFESSION',
        JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'TIDEWARD_PILL_RECIPE')),
        JSON_OBJECT('exp', 145, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))),
        'TIDEWARD_BREWER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
