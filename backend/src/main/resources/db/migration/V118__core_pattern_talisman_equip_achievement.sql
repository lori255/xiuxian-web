INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8069,
        'CORE_PATTERN_TALISMAN_WEARER',
        '佩纹稳息',
        'RARE',
        JSON_OBJECT('mp', 12, 'defense', 2),
        '首次佩戴丹纹护符稳住金丹回潮',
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
        8169,
        'CORE_PATTERN_TALISMAN_EQUIPPED',
        '佩纹稳息',
        'EQUIP_ITEM',
        JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_PATTERN_TALISMAN')),
        JSON_OBJECT('exp', 260, 'spiritStone', 68),
        'CORE_PATTERN_TALISMAN_WEARER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
