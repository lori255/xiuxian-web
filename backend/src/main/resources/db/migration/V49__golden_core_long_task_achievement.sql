INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8034, 'CORE_LIGHT_EDGE_KEEPER', '试锋守光', 'EPIC', JSON_OBJECT('attack', 3, 'defense', 2, 'mp', 12), '完成丹光试锋长期派遣', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8134, 'CORE_LIGHT_EDGE_TUNED', '试锋守光', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_LIGHT_EDGE_TUNING_240M')), JSON_OBJECT('exp', 360, 'spiritStone', 96, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_EDGE_KEEPER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
