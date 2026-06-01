INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8032, 'CORE_LIGHT_DUELIST', '照影定丹', 'EPIC', JSON_OBJECT('attack', 3, 'mp', 18), '击败丹光照影', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8132, 'CORE_LIGHT_SHADE_WIN', '照影定丹', 'BATTLE', JSON_OBJECT('actionType', 'BATTLE', 'targetCount', 1, 'detail', JSON_OBJECT('npc', 'CORE_LIGHT_SHADE')), JSON_OBJECT('exp', 390, 'spiritStone', 108, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_DUELIST', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
