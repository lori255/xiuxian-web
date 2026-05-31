CREATE TABLE IF NOT EXISTS player_intel (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    intel_type VARCHAR(32) NOT NULL,
    source_type VARCHAR(48) NOT NULL,
    source_id VARCHAR(96) NOT NULL DEFAULT '',
    title VARCHAR(128) NOT NULL,
    content_json JSON NOT NULL,
    visibility VARCHAR(24) NOT NULL DEFAULT 'PRIVATE',
    route_target VARCHAR(255) NOT NULL DEFAULT '',
    expires_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_intel_source (player_id, source_type, source_id, intel_type),
    INDEX idx_player_intel_list (player_id, visibility, expires_at, created_at),
    CONSTRAINT fk_player_intel_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
