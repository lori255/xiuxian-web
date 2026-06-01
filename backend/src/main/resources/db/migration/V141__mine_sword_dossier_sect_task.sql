INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (
        9020,
        'SECT_MINE_SWORD_DOSSIER_COPY',
        '抄录试剑卷宗',
        'SUPPORT',
        JSON_OBJECT('spiritStone', 24),
        JSON_OBJECT('exp', 190, 'spiritStone', 38, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
        60,
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);
