INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (
        10025,
        'MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M',
        '试剑剑印复校',
        'TALISMAN',
        210,
        JSON_OBJECT('spiritStone', 56),
        JSON_OBJECT('exp', 245, 'spiritStone', 30, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
        'TALISMAN',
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
    (11125, 'FORGING_BENCH', 'MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M', 4, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);
