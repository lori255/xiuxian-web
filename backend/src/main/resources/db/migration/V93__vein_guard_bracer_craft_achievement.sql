INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8057,
        'VEIN_GUARD_BRACER_SMITH',
        '护脉匠手',
        'RARE',
        JSON_OBJECT('hp', 12, 'defense', 2),
        '亲手锻造护脉腕甲',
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
        8157,
        'VEIN_GUARD_BRACER_CRAFTED',
        '护脉成甲',
        'PROFESSION',
        JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'VEIN_GUARD_BRACER_RECIPE')),
        JSON_OBJECT('exp', 160, 'spiritStone', 38, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))),
        'VEIN_GUARD_BRACER_SMITH',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
