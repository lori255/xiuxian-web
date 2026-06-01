INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5034,
        'DAILY_MINE_SWORD_BLANK',
        '完成一次剑坯矿槽引锋',
        'EXPLORE',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('event', 'MINE_SWORD_BLANK_SLOT', 'choice', 'PRY_SHARP_FRAGMENT', 'rewardItem', 'RUIN_SWORD_FRAGMENT', 'success', 'true')),
        JSON_OBJECT('exp', 140, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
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
