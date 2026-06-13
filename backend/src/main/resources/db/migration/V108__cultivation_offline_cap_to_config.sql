-- 闭关/打坐离线挂机结算上限从 application.yml(@Value 24h) 迁入 game_config，并下调到 10 小时。
-- 超过该时长不再累计修为与气血/灵力恢复（CultivationService.maxOfflineHours）。
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('cultivation.offline_settlement_max_hours', '10', '闭关/打坐离线结算最长时长（小时），超过不再累计', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
