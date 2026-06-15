INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('tower.overflow.hp_growth_percent', '15', '心魔塔战斗等级封顶后，每超出 1 层的气血/灵力线性成长百分比', 1),
    ('tower.overflow.attack_growth_percent', '10', '心魔塔战斗等级封顶后，每超出 1 层的攻击线性成长百分比', 1),
    ('tower.overflow.defense_growth_percent', '8', '心魔塔战斗等级封顶后，每超出 1 层的防御线性成长百分比', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
