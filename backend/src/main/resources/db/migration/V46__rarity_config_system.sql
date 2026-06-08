-- 稀有度系统配置化：创建稀有度配置表
-- 用于替代硬编码的稀有度判断、价格倍率等逻辑

CREATE TABLE IF NOT EXISTS rarity_config (
    id BIGINT PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE COMMENT '稀有度代码（如 COMMON）',
    name VARCHAR(64) NOT NULL COMMENT '稀有度名称（如 凡品）',
    display_order INT NOT NULL COMMENT '排序序号，用于排序显示',
    price_multiplier DECIMAL(5,2) NOT NULL DEFAULT 1.0 COMMENT '价格倍率',
    drop_weight INT NOT NULL DEFAULT 100 COMMENT '掉落权重（数值越大越容易掉落）',
    color_hex VARCHAR(7) DEFAULT '#FFFFFF' COMMENT '显示颜色（前端使用）',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_rarity_order (display_order, enabled),
    INDEX idx_rarity_code (code, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 迁移现有稀有度数据
INSERT INTO rarity_config (id, code, name, display_order, price_multiplier, drop_weight, color_hex) VALUES
    (1, 'COMMON', '凡品', 1, 1.0, 1000, '#CCCCCC'),
    (2, 'UNCOMMON', '良品', 2, 2.0, 400, '#00FF00'),
    (3, 'RARE', '上品', 3, 4.0, 150, '#0099FF'),
    (4, 'EPIC', '极品', 4, 8.0, 40, '#CC00FF'),
    (5, 'LEGENDARY', '传说', 5, 16.0, 10, '#FF9900')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    display_order = VALUES(display_order),
    price_multiplier = VALUES(price_multiplier),
    drop_weight = VALUES(drop_weight),
    color_hex = VALUES(color_hex),
    enabled = VALUES(enabled);
