INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8062,
        'DAIS_SWORD_TRACER',
        '台痕引剑',
        'RARE',
        JSON_OBJECT('attack', 2, 'mp', 10, 'defense', 1),
        '在金丹照影台循台边剑痕引出遗迹剑片',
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
        8162,
        'RUINS_DAIS_SWORD_MARK_TRACED',
        '台痕引锋',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'RUINS_DAIS_SWORD_MARK', 'choice', 'TRACE_SWORD_MARK', 'rewardItem', 'RUIN_SWORD_FRAGMENT', 'success', 'true')),
        JSON_OBJECT('exp', 300, 'spiritStone', 78, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'DAIS_SWORD_TRACER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
