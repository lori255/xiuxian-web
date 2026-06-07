CREATE TABLE IF NOT EXISTS item_alias (
    alias_code VARCHAR(64) PRIMARY KEY,
    canonical_code VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_item_alias_enabled (enabled, canonical_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO item_alias (alias_code, canonical_code, description, enabled)
VALUES
    ('spirit_stone', 'SPIRIT_STONE', '旧掉落表灵石别名', 1),
    ('wolf_fang', 'WOLF_FANG', '旧掉落表狼妖牙别名', 1),
    ('spirit_herb', 'SPIRIT_HERB', '旧掉落表凝露草别名', 1),
    ('foundation_manual_page', 'BREAKTHROUGH_PILL', '旧掉落表突破材料别名', 1)
ON DUPLICATE KEY UPDATE
    canonical_code = VALUES(canonical_code),
    description = VALUES(description),
    enabled = VALUES(enabled);
