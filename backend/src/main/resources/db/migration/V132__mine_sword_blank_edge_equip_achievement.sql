INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8078, 'MINE_SWORD_BLANK_EDGE_WIELDER', '温锋执剑', 'RARE', JSON_OBJECT('attack', 2, 'mp', 6), '首次装备矿槽温锋剑', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8178, 'MINE_SWORD_BLANK_EDGE_EQUIPPED', '温锋执剑', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'MINE_SWORD_BLANK_EDGE')), JSON_OBJECT('exp', 180, 'spiritStone', 46), 'MINE_SWORD_BLANK_EDGE_WIELDER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
