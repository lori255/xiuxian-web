INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10018, 'CORE_PATTERN_WARDING_240M', '守影定纹', 'TALISMAN', 240, JSON_OBJECT('spiritStone', 96), JSON_OBJECT('exp', 360, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1))), 'TALISMAN', 1)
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
    (11118, 'FORGING_BENCH', 'CORE_PATTERN_WARDING_240M', 5, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8041, 'CORE_PATTERN_WARDER', '守影定纹', 'EPIC', JSON_OBJECT('defense', 4, 'mp', 16), '完成守影定纹长期派遣', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8141, 'CORE_PATTERN_WARDING_DONE', '守影定纹', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_WARDING_240M')), JSON_OBJECT('exp', 380, 'spiritStone', 104, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1))), 'CORE_PATTERN_WARDER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5012, 'DAILY_CORE_PATTERN_WARDING', '完成一次守影定纹', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_WARDING_240M')), JSON_OBJECT('exp', 240, 'spiritStone', 62, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);
