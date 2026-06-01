INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9014, 'SECT_CORE_PATTERN_COPY', '校录照影丹纹', 'SUPPORT', JSON_OBJECT('spiritStone', 42), JSON_OBJECT('exp', 235, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 66, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);
