INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5023,
        'DAILY_ASH_BELL_TUNING',
        '完成一次灰响调炉',
        'LONG_TASK',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'ASH_BELL_TUNING_180M')),
        JSON_OBJECT('exp', 175, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))),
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
