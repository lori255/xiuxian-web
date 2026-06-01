INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8070,
        'CORE_PATTERN_SETTLED_CHARM_WEARER',
        '定佩合息',
        'EPIC',
        JSON_OBJECT('mp', 18, 'defense', 3),
        '首次佩戴丹纹定佩承住金丹回压',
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
        8170,
        'CORE_PATTERN_SETTLED_CHARM_EQUIPPED',
        '定佩合息',
        'EQUIP_ITEM',
        JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_PATTERN_SETTLED_CHARM')),
        JSON_OBJECT('exp', 320, 'spiritStone', 86),
        'CORE_PATTERN_SETTLED_CHARM_WEARER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
