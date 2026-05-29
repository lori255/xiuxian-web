CREATE TABLE IF NOT EXISTS world_chronicle (
    id BIGINT PRIMARY KEY,
    event_type VARCHAR(32) NOT NULL,
    player_id BIGINT NULL,
    title VARCHAR(128) NOT NULL,
    content VARCHAR(512) NOT NULL,
    payload_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_world_chronicle_time (created_at),
    INDEX idx_world_chronicle_type (event_type, created_at),
    INDEX idx_world_chronicle_player (player_id, created_at),
    CONSTRAINT fk_world_chronicle_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
