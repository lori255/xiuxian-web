CREATE TABLE IF NOT EXISTS world_state_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    summary VARCHAR(255) NOT NULL,
    modifier_json JSON NOT NULL,
    weight INT NOT NULL DEFAULT 1,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_world_state_template_enabled (enabled, weight)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_state_daily (
    id BIGINT PRIMARY KEY,
    state_date DATE NOT NULL,
    group_scope VARCHAR(64) NOT NULL DEFAULT 'GLOBAL',
    state_code VARCHAR(64) NOT NULL,
    generated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_world_state_daily_scope (state_date, group_scope),
    INDEX idx_world_state_daily_code (state_code),
    CONSTRAINT fk_world_state_daily_template FOREIGN KEY (state_code) REFERENCES world_state_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO world_state_template (id, code, name, summary, modifier_json, weight, enabled)
VALUES
    (2101, 'AURA_TIDE', '灵气潮汐', '天地灵气顺行，闭关吐纳更易形成周天。', JSON_OBJECT('cultivationRateMultiplier', 1.12, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.00, 'explorationRiskMultiplier', 0.95, 'rareDropChanceMultiplier', 1.00), 3, 1),
    (2102, 'BEAST_RESTLESS', '妖兽躁动', '山野妖气翻涌，战斗收益略有提升，外出需更谨慎。', JSON_OBJECT('cultivationRateMultiplier', 0.98, 'battleRewardMultiplier', 1.12, 'explorationRewardMultiplier', 1.00, 'explorationRiskMultiplier', 1.15, 'rareDropChanceMultiplier', 1.18), 2, 1),
    (2103, 'MARKET_BOOM', '坊市繁荣', '行商往来频繁，探索时更容易遇到有价值的线索。', JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.10, 'explorationRiskMultiplier', 0.90, 'rareDropChanceMultiplier', 1.05), 2, 1),
    (2104, 'SECRET_REALM_GLOW', '秘境显化', '远处古碑微光不散，探索机缘比往日更活跃。', JSON_OBJECT('cultivationRateMultiplier', 1.03, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.15, 'explorationRiskMultiplier', 0.85, 'rareDropChanceMultiplier', 1.30), 1, 1),
    (2105, 'CALM_SKY', '天象平稳', '今日天地气机平顺，适合按部就班修行。', JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.00, 'explorationRiskMultiplier', 1.00, 'rareDropChanceMultiplier', 1.00), 3, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    summary = VALUES(summary),
    modifier_json = VALUES(modifier_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);
