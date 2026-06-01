INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5028,
        'DAILY_CORE_PATTERN_TALISMAN',
        '完成一次丹纹护符绘制',
        'PROFESSION_CRAFT',
        1,
        'GOLDEN_CORE',
        JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'CORE_PATTERN_TALISMAN_RECIPE')),
        JSON_OBJECT('exp', 245, 'spiritStone', 66, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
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
