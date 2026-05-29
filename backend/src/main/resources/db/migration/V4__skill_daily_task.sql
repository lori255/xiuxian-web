INSERT INTO daily_task_template (id, code, name, task_type, target_count, reward_json, enabled)
VALUES
    (5004, 'DAILY_SKILL_1', '学习或升级一次功法', 'LEARN_SKILL', 1, JSON_OBJECT('exp', 90, 'spiritStone', 25), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);
