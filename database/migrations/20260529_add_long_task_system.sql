CREATE TABLE IF NOT EXISTS long_task_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    task_type VARCHAR(32) NOT NULL,
    duration_minutes INT NOT NULL,
    cost_json JSON NOT NULL,
    reward_json JSON NOT NULL,
    slot_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_long_task_template_enabled (enabled, task_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_long_task (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    template_code VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'RUNNING',
    slot_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    cost_json JSON NOT NULL,
    reward_json JSON NOT NULL,
    started_at DATETIME NOT NULL,
    finish_at DATETIME NOT NULL,
    claimed_at DATETIME NULL,
    canceled_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_long_task_status (player_id, status, finish_at),
    INDEX idx_player_long_task_template (template_code),
    CONSTRAINT fk_player_long_task_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_long_task_template FOREIGN KEY (template_code) REFERENCES long_task_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10001, 'DEEP_CULTIVATION_2H', '深度闭关', 'CULTIVATION', 120, JSON_OBJECT('spiritStone', 20), JSON_OBJECT('exp', 260, 'spiritStone', 20), 'CULTIVATION', 1),
    (10002, 'SPIRIT_FIELD_CARE_1H', '灵田培育', 'FIELD', 60, JSON_OBJECT(), JSON_OBJECT('exp', 80, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2))), 'FIELD', 1),
    (10003, 'ARTIFACT_WARMING_90M', '法宝温养', 'ARTIFACT', 90, JSON_OBJECT('spiritStone', 30), JSON_OBJECT('exp', 120, 'spiritStone', 35, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SMALL_SPIRIT_STONE_POUCH', 'quantity', 1))), 'ARTIFACT', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    duration_minutes = VALUES(duration_minutes),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    slot_type = VALUES(slot_type),
    enabled = VALUES(enabled);
