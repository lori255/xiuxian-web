INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8049,
        'PATTERN_LEDGER_KEEPER',
        '墨账执笔',
        'RARE',
        JSON_OBJECT('mp', 12, 'defense', 2),
        '完成青云墨账事件链',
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
        8149,
        'MARKET_PATTERN_LEDGER_DONE',
        '青云墨账',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('chainCode', 'MARKET_PATTERN_LEDGER', 'effect', 'MARKET', 'status', 'COMPLETED')),
        JSON_OBJECT('exp', 260, 'spiritStone', 72, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'PATTERN_LEDGER_KEEPER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
