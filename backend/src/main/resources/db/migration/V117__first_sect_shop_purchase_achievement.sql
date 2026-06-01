INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8068,
        'SECT_SHOP_BUYER',
        '宗坊采办',
        'COMMON',
        JSON_OBJECT('mp', 4),
        '首次在宗门商店完成兑换',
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
        8168,
        'FIRST_SECT_SHOP_PURCHASE',
        '宗坊初兑',
        'SECT_SHOP_PURCHASE',
        JSON_OBJECT('actionType', 'SECT_SHOP_PURCHASE', 'targetCount', 1),
        JSON_OBJECT('exp', 85, 'spiritStone', 18, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))),
        'SECT_SHOP_BUYER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
