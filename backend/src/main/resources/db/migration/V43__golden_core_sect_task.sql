INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9013, 'SECT_CORE_LIGHT_NOTES', '护送丹光札记', 'SUPPORT', JSON_OBJECT('spiritStone', 36), JSON_OBJECT('exp', 220, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 62, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);
