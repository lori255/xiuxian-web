INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5025,
        'DAILY_CORE_SEED_PILL',
        '完成一次凝丹引炼制',
        'PROFESSION_CRAFT',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'CORE_SEED_PILL_RECIPE')),
        JSON_OBJECT('exp', 205, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1))),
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
