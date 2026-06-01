INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (
        10022,
        'MINE_SWORD_BLANK_TEMPERING_150M',
        '剑坯温养',
        'ARTIFACT',
        150,
        JSON_OBJECT('spiritStone', 48),
        JSON_OBJECT('exp', 225, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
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
    (11122, 'FORGING_BENCH', 'MINE_SWORD_BLANK_TEMPERING_150M', 3, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);
