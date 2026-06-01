INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8050,
        'LEDGER_REVIEWER',
        '墨账校手',
        'RARE',
        JSON_OBJECT('mp', 10, 'defense', 2),
        '完成青云墨账复核',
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
        8150,
        'MARKET_PATTERN_LEDGER_REVIEWED',
        '墨账复核',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'MARKET_PATTERN_LEDGER_REVIEW', 'choice', 'BUY_LEDGER_INK_SAMPLE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')),
        JSON_OBJECT('exp', 230, 'spiritStone', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'LEDGER_REVIEWER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
