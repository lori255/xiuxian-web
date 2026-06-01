INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10019, 'CORE_PATTERN_CORRIDOR_TUNING_240M', '回廊调纹', 'TALISMAN', 240, JSON_OBJECT('spiritStone', 104), JSON_OBJECT('exp', 375, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'TALISMAN', 1)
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
    (11119, 'FORGING_BENCH', 'CORE_PATTERN_CORRIDOR_TUNING_240M', 5, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8043, 'CORE_PATTERN_TUNER', '回廊调纹', 'EPIC', JSON_OBJECT('defense', 3, 'mp', 20, 'attack', 1), '完成回廊调纹长期派遣', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8143, 'CORE_PATTERN_CORRIDOR_TUNED', '回廊调纹', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_CORRIDOR_TUNING_240M')), JSON_OBJECT('exp', 400, 'spiritStone', 112, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_TUNER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5014, 'DAILY_CORE_PATTERN_TUNING', '完成一次回廊调纹', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_CORRIDOR_TUNING_240M')), JSON_OBJECT('exp', 255, 'spiritStone', 68, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);
