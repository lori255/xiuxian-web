ALTER TABLE player_exploration_session
    ADD COLUMN supply_snapshot_json JSON NULL AFTER tile_context_json;
