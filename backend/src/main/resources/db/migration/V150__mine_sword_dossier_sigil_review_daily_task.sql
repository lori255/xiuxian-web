INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5045,
        'DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW',
        '完成一次试剑剑印复校',
        'LONG_TASK',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M')),
        JSON_OBJECT('exp', 190, 'spiritStone', 52, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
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
