INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5027,
        'DAILY_CORE_LIGHT_SWORD',
        '完成一次丹光小剑锻造',
        'PROFESSION_CRAFT',
        1,
        'GOLDEN_CORE',
        JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'CORE_LIGHT_SWORD_RECIPE')),
        JSON_OBJECT('exp', 255, 'spiritStone', 68, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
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
