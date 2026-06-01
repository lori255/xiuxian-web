INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (
        9018,
        'SECT_MINE_SWORD_BLANK',
        '校验矿槽剑坯',
        'SUPPORT',
        JSON_OBJECT('spiritStone', 28),
        JSON_OBJECT('exp', 175, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
        54,
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);
