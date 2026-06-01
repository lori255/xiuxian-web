INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5041,
        'DAILY_MINE_SWORD_TRIAL_DOSSIER',
        '完成一次矿槽试剑卷宗',
        'EXPLORE',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('chainCode', 'MINE_SWORD_TRIAL_DOSSIER', 'status', 'COMPLETED')),
        JSON_OBJECT('exp', 155, 'spiritStone', 40, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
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
