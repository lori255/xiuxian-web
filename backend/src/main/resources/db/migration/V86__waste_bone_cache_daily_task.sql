INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5022,
        'DAILY_WASTE_BONE_CACHE',
        '完成一次焦骨藏匣',
        'EXPLORE',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('event', 'WASTE_BONE_CACHE', 'choice', 'OPEN_CACHE', 'rewardItem', 'SCORCHED_BONE_PLATE', 'success', 'true')),
        JSON_OBJECT('exp', 145, 'spiritStone', 38, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))),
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
