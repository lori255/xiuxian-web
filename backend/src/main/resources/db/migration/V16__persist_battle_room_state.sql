CREATE TABLE IF NOT EXISTS battle_room_state (
    room_id VARCHAR(64) PRIMARY KEY,
    player_id BIGINT NOT NULL,
    defender_player_id BIGINT NULL,
    source_type VARCHAR(64) NOT NULL DEFAULT 'DIRECT',
    source_id VARCHAR(128) NULL,
    status VARCHAR(24) NOT NULL,
    turn_deadline DATETIME NULL,
    room_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_battle_room_state_player (player_id, status, updated_at),
    INDEX idx_battle_room_state_defender (defender_player_id, status, updated_at),
    INDEX idx_battle_room_state_timeout (status, turn_deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
