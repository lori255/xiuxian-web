INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (
        10023,
        'MINE_SWORD_TRIAL_REFORGE_120M',
        '试剑回炉',
        'ARTIFACT',
        120,
        JSON_OBJECT('spiritStone', 42),
        JSON_OBJECT('exp', 210, 'spiritStone', 22, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
        'ARTIFACT',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    duration_minutes = VALUES(duration_minutes),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    slot_type = VALUES(slot_type),
    enabled = VALUES(enabled);

INSERT INTO facility_task (id, facility_code, long_task_template_code, required_level, enabled)
VALUES
    (11123, 'FORGING_BENCH', 'MINE_SWORD_TRIAL_REFORGE_120M', 3, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5039, 'DAILY_MINE_SWORD_TRIAL_REFORGE', '完成一次试剑回炉', 'LONG_TASK', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_TRIAL_REFORGE_120M')), JSON_OBJECT('exp', 170, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8081, 'MINE_SWORD_TRIAL_REFORGER', '试剑回炉', 'RARE', JSON_OBJECT('attack', 2, 'defense', 1, 'mp', 5), '完成矿槽试剑后的回炉复核', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8181, 'MINE_SWORD_TRIAL_REFORGED', '试剑回炉', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_TRIAL_REFORGE_120M')), JSON_OBJECT('exp', 215, 'spiritStone', 56, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_TRIAL_REFORGER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
