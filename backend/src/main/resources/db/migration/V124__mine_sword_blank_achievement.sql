INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8074, 'MINE_SWORD_BLANK_TRACER', '矿槽引锋', 'RARE', JSON_OBJECT('attack', 2, 'defense', 1), '在黑石矿脉剑坯矿槽撬出锋意碎片', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8174, 'MINE_SWORD_BLANK_FRAGMENT_PRIED', '矿槽引锋', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'MINE_SWORD_BLANK_SLOT', 'choice', 'PRY_SHARP_FRAGMENT', 'rewardItem', 'RUIN_SWORD_FRAGMENT', 'success', 'true')), JSON_OBJECT('exp', 205, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 'MINE_SWORD_BLANK_TRACER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
