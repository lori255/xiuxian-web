INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8063,
        'CORE_PRESSURE_TRIALIST',
        '金痕试压',
        'RARE',
        JSON_OBJECT('mp', 12, 'defense', 2),
        '在金丹照影台硬接金影压痕试炼',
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
        8163,
        'RUINS_CORE_PRESSURE_TRACE_WITHSTOOD',
        '金痕稳压',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'RUINS_CORE_PRESSURE_TRACE', 'choice', 'WITHSTAND_TRACE', 'rewardItem', 'CORE_PRESSURE_PILL', 'success', 'true')),
        JSON_OBJECT('exp', 320, 'spiritStone', 84, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'CORE_PRESSURE_TRIALIST',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
