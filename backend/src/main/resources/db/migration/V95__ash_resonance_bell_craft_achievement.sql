INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8059,
        'ASH_BELL_FORGER',
        '灰铃铸手',
        'RARE',
        JSON_OBJECT('mp', 12, 'defense', 2, 'attack', 1),
        '亲手锻造灰响铃',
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
        8159,
        'ASH_RESONANCE_BELL_CRAFTED',
        '灰铃定响',
        'PROFESSION',
        JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'ASH_RESONANCE_BELL_RECIPE')),
        JSON_OBJECT('exp', 225, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))),
        'ASH_BELL_FORGER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
