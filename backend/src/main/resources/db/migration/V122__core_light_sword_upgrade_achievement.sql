INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8073, 'CORE_LIGHT_SWORD_FORGED_HAND', '丹光淬锋', 'RARE', JSON_OBJECT('attack', 3, 'mp', 8), '第一次强化丹光小剑，使剑芒更凝练', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8173, 'CORE_LIGHT_SWORD_UPGRADED', '丹光淬锋', 'UPGRADE_EQUIPMENT', JSON_OBJECT('actionType', 'UPGRADE_EQUIPMENT', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_LIGHT_SWORD')), JSON_OBJECT('exp', 250, 'spiritStone', 64), 'CORE_LIGHT_SWORD_FORGED_HAND', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
