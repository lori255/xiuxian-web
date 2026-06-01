INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5032,
        'DAILY_RUINS_CORE_LIGHT_FILAMENT',
        '完成一次丹光细缕收拢',
        'EXPLORE',
        1,
        'GOLDEN_CORE',
        JSON_OBJECT('detail', JSON_OBJECT('event', 'RUINS_CORE_LIGHT_FILAMENT', 'choice', 'COLLECT_FILAMENT', 'rewardItem', 'CORE_LIGHT_FRAGMENT', 'success', 'true')),
        JSON_OBJECT('exp', 230, 'spiritStone', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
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
