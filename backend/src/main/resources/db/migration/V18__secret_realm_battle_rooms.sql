ALTER TABLE player_secret_run
    ADD COLUMN pending_step INT NULL AFTER current_step,
    ADD COLUMN battle_room_id VARCHAR(64) NULL AFTER pending_step,
    ADD INDEX idx_player_secret_run_battle (battle_room_id, status);
