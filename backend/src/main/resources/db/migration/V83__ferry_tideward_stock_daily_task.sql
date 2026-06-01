INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5020,
        'DAILY_FERRY_TIDEWARD_STOCK',
        '完成一次避潮备药',
        'EXPLORE',
        1,
        'QI_REFINING',
        JSON_OBJECT('detail', JSON_OBJECT('event', 'FERRY_TIDEWARD_STOCK', 'choice', 'BUY_TIDEWARD_PILL', 'rewardItem', 'TIDEWARD_PILL', 'success', 'true')),
        JSON_OBJECT('exp', 115, 'spiritStone', 30, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))),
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
