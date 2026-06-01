INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5019,
        'DAILY_MARKET_PATTERN_LEDGER_REVIEW',
        '完成一次墨账复核',
        'EXPLORE',
        1,
        'QI_REFINING',
        JSON_OBJECT('detail', JSON_OBJECT('event', 'MARKET_PATTERN_LEDGER_REVIEW', 'choice', 'BUY_LEDGER_INK_SAMPLE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')),
        JSON_OBJECT('exp', 120, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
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
