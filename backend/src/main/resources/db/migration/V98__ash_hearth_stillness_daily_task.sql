INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5024,
        'DAILY_ASH_HEARTH_STILLNESS',
        '完成一次熔窟定息',
        'LONG_TASK',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'ASH_HEARTH_STILLNESS_180M')),
        JSON_OBJECT('exp', 185, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1))),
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
