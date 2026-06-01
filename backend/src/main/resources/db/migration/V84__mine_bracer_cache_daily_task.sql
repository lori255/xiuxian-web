INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5021,
        'DAILY_MINE_BRACER_CACHE',
        '完成一次护脉残匣',
        'EXPLORE',
        1,
        'QI_REFINING',
        JSON_OBJECT('detail', JSON_OBJECT('event', 'MINE_BRACER_CACHE', 'choice', 'PRY_VEIN_CORE', 'rewardItem', 'IRON_VEIN_CORE', 'success', 'true')),
        JSON_OBJECT('exp', 125, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))),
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
