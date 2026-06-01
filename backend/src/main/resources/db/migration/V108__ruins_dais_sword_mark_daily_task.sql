INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5033,
        'DAILY_RUINS_DAIS_SWORD_MARK',
        '完成一次台边剑痕引光',
        'EXPLORE',
        1,
        'GOLDEN_CORE',
        JSON_OBJECT('detail', JSON_OBJECT('event', 'RUINS_DAIS_SWORD_MARK', 'choice', 'TRACE_SWORD_MARK', 'rewardItem', 'RUIN_SWORD_FRAGMENT', 'success', 'true')),
        JSON_OBJECT('exp', 225, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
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
