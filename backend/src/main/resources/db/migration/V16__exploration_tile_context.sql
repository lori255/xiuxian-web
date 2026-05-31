ALTER TABLE player_exploration_session
    ADD COLUMN tile_id BIGINT NULL AFTER region_id,
    ADD COLUMN terrain_type VARCHAR(32) NOT NULL DEFAULT '' AFTER tile_id,
    ADD COLUMN tile_context_json JSON NULL AFTER terrain_type,
    ADD INDEX idx_explore_session_tile (tile_id);
