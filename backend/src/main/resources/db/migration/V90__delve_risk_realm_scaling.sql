-- 探幽风险计算支持境界差异修正

INSERT INTO game_config (config_key, config_value, description, enabled) VALUES
('delve.risk_per_realm_diff', '5', '探幽风险每境界等级差异的百分比变化', 1),
('delve.risk_min', '5', '探幽最低风险百分比', 1),
('delve.risk_max', '95', '探幽最高风险百分比', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
