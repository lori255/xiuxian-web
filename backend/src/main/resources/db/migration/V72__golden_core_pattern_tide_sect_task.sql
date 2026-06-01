INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9015, 'SECT_CORE_PATTERN_TIDE_LOG', '巡记丹纹回潮', 'SUPPORT', JSON_OBJECT('spiritStone', 38), JSON_OBJECT('exp', 245, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2))), 68, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);
