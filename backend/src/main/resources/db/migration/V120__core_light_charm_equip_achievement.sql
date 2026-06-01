INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8071, 'CORE_LIGHT_CHARM_WEARER', '丹光护坠', 'RARE', JSON_OBJECT('mp', 10, 'defense', 1), '首次佩戴丹光符坠稳住金丹初潮', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8171, 'CORE_LIGHT_CHARM_EQUIPPED', '丹光护坠', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_LIGHT_CHARM')), JSON_OBJECT('exp', 160, 'spiritStone', 38), 'CORE_LIGHT_CHARM_WEARER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
