INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8079, 'MINE_SWORD_BLANK_EDGE_FORGED_HAND', '温锋初淬', 'RARE', JSON_OBJECT('attack', 3, 'defense', 1), '第一次强化矿槽温锋剑', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8179, 'MINE_SWORD_BLANK_EDGE_UPGRADED', '温锋初淬', 'UPGRADE_EQUIPMENT', JSON_OBJECT('actionType', 'UPGRADE_EQUIPMENT', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'MINE_SWORD_BLANK_EDGE')), JSON_OBJECT('exp', 205, 'spiritStone', 52), 'MINE_SWORD_BLANK_EDGE_FORGED_HAND', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
