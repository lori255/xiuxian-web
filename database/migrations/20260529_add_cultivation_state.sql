ALTER TABLE player
    ADD COLUMN cultivation_status VARCHAR(24) NOT NULL DEFAULT 'IDLE' AFTER last_online_at,
    ADD COLUMN cultivation_started_at DATETIME NULL AFTER cultivation_status,
    ADD INDEX idx_player_cultivation_status (cultivation_status, cultivation_started_at);
