INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5035,
        'DAILY_SECT_MINE_SWORD_BLANK',
        '完成一次矿槽剑坯宗门校验',
        'SECT_CONTRIBUTION',
        54,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_BLANK')),
        JSON_OBJECT('exp', 160, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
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
