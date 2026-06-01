INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5029,
        'DAILY_CORE_LIGHT_EDGE_TUNING',
        '完成一次丹光试锋',
        'LONG_TASK',
        1,
        'GOLDEN_CORE',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_LIGHT_EDGE_TUNING_240M')),
        JSON_OBJECT('exp', 250, 'spiritStone', 66, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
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
