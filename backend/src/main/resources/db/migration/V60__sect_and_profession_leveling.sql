INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('sect.max_level', '10', '宗门最高等级', 1),
    ('sect.upgrade_costs', '2400,7200,15000,30000,54000,90000,140000,210000,300000', '宗门逐级升级资金消耗，依次对应 Lv.1->2 到 Lv.9->10', 1),
    ('profession.max_level', '10', '副业最高等级', 1),
    ('profession.level_exp_base', '100', '副业升级经验基数，升级所需经验=基数*当前等级^2', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
