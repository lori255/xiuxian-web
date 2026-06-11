-- 将门派商店刷新数量、技能遗忘退款比例等硬编码常量迁移到 game_config

INSERT INTO game_config (config_key, config_value, description, enabled) VALUES
('sect.shop.daily_equipment_per_level', '2', '门派商店每等级每日装备数量', 1),
('sect.shop.daily_pills_per_level', '3', '门派商店每等级每日丹药数量', 1),
('sect.shop.daily_materials_per_level', '2', '门派商店每等级每日材料数量', 1),
('sect.shop.daily_talismans_per_level', '1', '门派商店每等级每日符箓数量', 1),
('skill.forget_refund_percent', '30', '遗忘技能退还经验/灵石的百分比', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
