-- Rebalance delve risk so same-realm nodes sit around 30% instead of high danger
-- values driving the risk into the 80-95% range.

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('delve.same_realm_base_risk', '30', '同境界探幽基础风险百分比', 1),
    ('delve.depth_risk_step', '3', '探幽每深入一层增加的风险百分比', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
