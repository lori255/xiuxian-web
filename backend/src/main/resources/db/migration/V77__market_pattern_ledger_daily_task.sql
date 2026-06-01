INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5018,
        'DAILY_MARKET_PATTERN_LEDGER',
        '完成一次青云墨账',
        'EXPLORE',
        1,
        'QI_REFINING',
        JSON_OBJECT('detail', JSON_OBJECT('chainCode', 'MARKET_PATTERN_LEDGER', 'status', 'COMPLETED')),
        JSON_OBJECT('exp', 130, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);
