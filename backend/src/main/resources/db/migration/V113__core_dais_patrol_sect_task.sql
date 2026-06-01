INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (
        9017,
        'SECT_CORE_DAIS_PATROL',
        '巡照台边痕路',
        'SUPPORT',
        JSON_OBJECT('spiritStone', 40),
        JSON_OBJECT('exp', 250, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        70,
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);
