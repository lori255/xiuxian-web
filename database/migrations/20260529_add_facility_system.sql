CREATE TABLE IF NOT EXISTS facility_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    facility_type VARCHAR(32) NOT NULL,
    max_level INT NOT NULL DEFAULT 1,
    base_slot_count INT NOT NULL DEFAULT 0,
    upgrade_cost_json JSON NOT NULL,
    effect_json JSON NOT NULL,
    description VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_facility_template_enabled (enabled, facility_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_facility (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    facility_code VARCHAR(64) NOT NULL,
    level INT NOT NULL DEFAULT 1,
    slot_count INT NOT NULL DEFAULT 0,
    unlocked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_facility (player_id, facility_code),
    INDEX idx_player_facility_player (player_id, level),
    CONSTRAINT fk_player_facility_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_facility_template FOREIGN KEY (facility_code) REFERENCES facility_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS facility_slot (
    id BIGINT PRIMARY KEY,
    player_facility_id BIGINT NOT NULL,
    slot_index INT NOT NULL,
    slot_type VARCHAR(32) NOT NULL,
    unlocked TINYINT NOT NULL DEFAULT 1,
    occupied_task_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_facility_slot (player_facility_id, slot_index),
    INDEX idx_facility_slot_task (occupied_task_id),
    CONSTRAINT fk_facility_slot_facility FOREIGN KEY (player_facility_id) REFERENCES player_facility(id),
    CONSTRAINT fk_facility_slot_task FOREIGN KEY (occupied_task_id) REFERENCES player_long_task(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS facility_task (
    id BIGINT PRIMARY KEY,
    facility_code VARCHAR(64) NOT NULL,
    long_task_template_code VARCHAR(64) NOT NULL,
    required_level INT NOT NULL DEFAULT 1,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_facility_task (facility_code, long_task_template_code),
    INDEX idx_facility_task_template (long_task_template_code, enabled),
    CONSTRAINT fk_facility_task_facility FOREIGN KEY (facility_code) REFERENCES facility_template(code),
    CONSTRAINT fk_facility_task_template FOREIGN KEY (long_task_template_code) REFERENCES long_task_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO facility_template (id, code, name, facility_type, max_level, base_slot_count, upgrade_cost_json, effect_json, description, enabled)
VALUES
    (11001, 'CAVE_DWELLING', '洞府', 'CULTIVATION', 5, 1, JSON_OBJECT('1', JSON_OBJECT('spiritStone', 40), '2', JSON_OBJECT('spiritStone', 120), '3', JSON_OBJECT('spiritStone', 260), '4', JSON_OBJECT('spiritStone', 520), '5', JSON_OBJECT('spiritStone', 900)), JSON_OBJECT('cultivationBonusPercent', JSON_OBJECT('1', 5, '2', 9, '3', 14, '4', 20, '5', 28)), '布置聚灵阵，提升闭关收益，并解锁深度闭关派遣。', 1),
    (11002, 'SPIRIT_FIELD', '灵田', 'FIELD', 5, 1, JSON_OBJECT('1', JSON_OBJECT('spiritStone', 30), '2', JSON_OBJECT('spiritStone', 90), '3', JSON_OBJECT('spiritStone', 220), '4', JSON_OBJECT('spiritStone', 480), '5', JSON_OBJECT('spiritStone', 820)), JSON_OBJECT('taskRewardBonusPercent', JSON_OBJECT('1', 0, '2', 5, '3', 10, '4', 16, '5', 24)), '开辟小药园，解锁灵田培育派遣，后续可扩展种植。', 1),
    (11003, 'FORGING_BENCH', '炼器台', 'ARTIFACT', 5, 1, JSON_OBJECT('1', JSON_OBJECT('spiritStone', 50), '2', JSON_OBJECT('spiritStone', 140), '3', JSON_OBJECT('spiritStone', 300), '4', JSON_OBJECT('spiritStone', 600), '5', JSON_OBJECT('spiritStone', 980)), JSON_OBJECT('repairDiscountPercent', JSON_OBJECT('1', 0, '2', 5, '3', 10, '4', 15, '5', 20)), '安置炼器炉与温养阵，解锁法宝温养派遣。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    facility_type = VALUES(facility_type),
    max_level = VALUES(max_level),
    base_slot_count = VALUES(base_slot_count),
    upgrade_cost_json = VALUES(upgrade_cost_json),
    effect_json = VALUES(effect_json),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO facility_task (id, facility_code, long_task_template_code, required_level, enabled)
VALUES
    (11101, 'CAVE_DWELLING', 'DEEP_CULTIVATION_2H', 1, 1),
    (11102, 'SPIRIT_FIELD', 'SPIRIT_FIELD_CARE_1H', 1, 1),
    (11103, 'FORGING_BENCH', 'ARTIFACT_WARMING_90M', 1, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);
