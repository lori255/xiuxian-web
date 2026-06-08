-- 境界系统配置化：创建境界配置表
-- 用于替代硬编码的境界判断逻辑

CREATE TABLE IF NOT EXISTS realm_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE COMMENT '境界代码（如 QI_REFINING）',
    name VARCHAR(64) NOT NULL COMMENT '境界名称（如 练气）',
    display_order INT NOT NULL COMMENT '境界序号，用于比较境界高低',
    min_exp BIGINT NOT NULL DEFAULT 0 COMMENT '突破到此境界所需最低经验',
    stat_multiplier DECIMAL(5,2) NOT NULL DEFAULT 1.0 COMMENT '属性倍率',
    description VARCHAR(255) DEFAULT '' COMMENT '境界描述',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_realm_order (display_order, enabled),
    INDEX idx_realm_code (code, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 迁移现有境界数据
INSERT INTO realm_template (id, code, name, display_order, min_exp, stat_multiplier, description) VALUES
    (1, 'QI_REFINING', '练气', 0, 0, 1.0, '修仙入门境界，淬炼气海、吐纳灵气'),
    (2, 'FOUNDATION', '筑基', 1, 5000, 2.5, '筑就道基，真气化灵力，寿元大增'),
    (3, 'GOLDEN_CORE', '金丹', 2, 25000, 6.0, '凝结金丹，神识初成，可御器飞行'),
    (4, 'NASCENT_SOUL', '元婴', 3, 100000, 15.0, '元婴出窍，神魂强大，掌控天地灵气')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    display_order = VALUES(display_order),
    min_exp = VALUES(min_exp),
    stat_multiplier = VALUES(stat_multiplier),
    description = VALUES(description),
    enabled = VALUES(enabled);
