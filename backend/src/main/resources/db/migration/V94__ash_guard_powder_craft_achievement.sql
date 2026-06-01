INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8058,
        'ASH_GUARD_APOTHECARY',
        '灰脉药手',
        'RARE',
        JSON_OBJECT('hp', 10, 'mp', 8),
        '亲手炼制灰骨护脉散',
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
        8158,
        'ASH_GUARD_POWDER_CRAFTED',
        '灰散护脉',
        'PROFESSION',
        JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'ASH_GUARD_POWDER_RECIPE')),
        JSON_OBJECT('exp', 185, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))),
        'ASH_GUARD_APOTHECARY',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
