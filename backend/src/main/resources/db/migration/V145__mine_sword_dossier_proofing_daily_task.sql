INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5043,
        'DAILY_MINE_SWORD_DOSSIER_PROOFING',
        '完成一次试剑卷宗校样',
        'LONG_TASK',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_DOSSIER_PROOFING_180M')),
        JSON_OBJECT('exp', 180, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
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
