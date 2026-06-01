INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5030,
        'DAILY_CORE_LIGHT_TEMPERING',
        '完成一次金丹照影温养',
        'LONG_TASK',
        1,
        'GOLDEN_CORE',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_LIGHT_TEMPERING_240M')),
        JSON_OBJECT('exp', 245, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1))),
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
