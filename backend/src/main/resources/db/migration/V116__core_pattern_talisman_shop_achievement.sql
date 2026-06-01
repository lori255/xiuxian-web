INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8067,
        'SECT_PATTERN_TALISMAN_BUYER',
        '宗坊护符',
        'RARE',
        JSON_OBJECT('mp', 12, 'defense', 2),
        '在四级宗门商店兑换丹纹护符',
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
        8167,
        'SECT_CORE_PATTERN_TALISMAN_BOUGHT',
        '宗坊入符',
        'SECT_SHOP_PURCHASE',
        JSON_OBJECT('actionType', 'SECT_SHOP_PURCHASE', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_PATTERN_TALISMAN')),
        JSON_OBJECT('exp', 240, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'SECT_PATTERN_TALISMAN_BUYER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
