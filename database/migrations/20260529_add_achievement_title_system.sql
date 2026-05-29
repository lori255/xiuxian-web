CREATE TABLE IF NOT EXISTS title_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    rarity VARCHAR(24) NOT NULL,
    attr_json JSON NOT NULL,
    source_text VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_title_template_enabled (enabled, rarity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS achievement_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    achievement_type VARCHAR(32) NOT NULL,
    condition_json JSON NOT NULL,
    reward_json JSON NOT NULL,
    title_code VARCHAR(64) NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_achievement_template_enabled (enabled, achievement_type),
    CONSTRAINT fk_achievement_template_title FOREIGN KEY (title_code) REFERENCES title_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_achievement (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    achievement_code VARCHAR(64) NOT NULL,
    progress INT NOT NULL DEFAULT 0,
    completed TINYINT NOT NULL DEFAULT 0,
    completed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_achievement (player_id, achievement_code),
    INDEX idx_player_achievement_completed (player_id, completed, completed_at),
    CONSTRAINT fk_player_achievement_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_achievement_template FOREIGN KEY (achievement_code) REFERENCES achievement_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_title (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    title_code VARCHAR(64) NOT NULL,
    equipped TINYINT NOT NULL DEFAULT 0,
    acquired_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_title (player_id, title_code),
    INDEX idx_player_title_equipped (player_id, equipped),
    CONSTRAINT fk_player_title_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_title_template FOREIGN KEY (title_code) REFERENCES title_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8001, 'FIELD_WALKER', '灵田初行', 'COMMON', JSON_OBJECT('hp', 6), '完成首次区域探索', 1),
    (8002, 'DEMON_HUNTER_INITIATE', '斩妖入门', 'UNCOMMON', JSON_OBJECT('attack', 2), '赢得首次 NPC 战斗', 1),
    (8003, 'PILL_TASTER', '识丹小成', 'COMMON', JSON_OBJECT('mp', 8), '首次服用丹药并承受丹毒', 1),
    (8004, 'REALM_BREAKER', '破境者', 'RARE', JSON_OBJECT('attack', 3, 'defense', 2), '完成一次境界突破尝试', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8101, 'FIRST_EXPLORE', '初入山门', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1), JSON_OBJECT('exp', 60, 'spiritStone', 10), 'FIELD_WALKER', 1),
    (8102, 'FIRST_BATTLE_WIN', '初斩妖邪', 'BATTLE', JSON_OBJECT('actionType', 'BATTLE', 'targetCount', 1), JSON_OBJECT('exp', 90, 'spiritStone', 20), 'DEMON_HUNTER_INITIATE', 1),
    (8103, 'FIRST_PILL_USE', '丹火初试', 'USE_PILL', JSON_OBJECT('actionType', 'USE_PILL', 'targetCount', 1), JSON_OBJECT('exp', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))), 'PILL_TASTER', 1),
    (8104, 'FIRST_BREAKTHROUGH_ATTEMPT', '叩问关隘', 'BREAKTHROUGH', JSON_OBJECT('actionType', 'BREAKTHROUGH', 'targetCount', 1), JSON_OBJECT('exp', 120, 'spiritStone', 30), 'REALM_BREAKER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
