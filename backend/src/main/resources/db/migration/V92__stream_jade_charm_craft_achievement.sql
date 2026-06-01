INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8056,
        'STREAM_JADE_CHARMER',
        '溪玉坠手',
        'UNCOMMON',
        JSON_OBJECT('mp', 8, 'defense', 1),
        '亲手绘制溪玉符坠',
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
        8156,
        'STREAM_JADE_CHARM_CRAFTED',
        '溪玉成坠',
        'PROFESSION',
        JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'STREAM_JADE_CHARM_RECIPE')),
        JSON_OBJECT('exp', 148, 'spiritStone', 35, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))),
        'STREAM_JADE_CHARMER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
