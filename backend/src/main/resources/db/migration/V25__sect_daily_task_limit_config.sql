INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('sect.daily_task_limit', '5', '每日可完成宗门任务数量上限', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
