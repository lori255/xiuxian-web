INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5042,
        'DAILY_SECT_MINE_SWORD_DOSSIER_COPY',
        '完成一次试剑卷宗抄录',
        'SECT_CONTRIBUTION',
        60,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_DOSSIER_COPY')),
        JSON_OBJECT('exp', 175, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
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
