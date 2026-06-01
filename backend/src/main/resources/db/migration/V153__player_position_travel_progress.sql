ALTER TABLE player_position
    ADD COLUMN destination_node_id BIGINT NULL AFTER current_node_id,
    ADD COLUMN destination_tile_id BIGINT NULL AFTER destination_node_id,
    ADD COLUMN travel_started_at DATETIME NULL AFTER destination_tile_id,
    ADD COLUMN travel_arrive_at DATETIME NULL AFTER travel_started_at,
    ADD INDEX idx_player_position_destination_node (destination_node_id),
    ADD CONSTRAINT fk_player_position_destination_node FOREIGN KEY (destination_node_id) REFERENCES map_node(id),
    ADD CONSTRAINT fk_player_position_destination_tile FOREIGN KEY (destination_tile_id) REFERENCES world_tile(id);
