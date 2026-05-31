CREATE TABLE IF NOT EXISTS world_tile (
    id BIGINT PRIMARY KEY,
    x INT NOT NULL,
    y INT NOT NULL,
    region_id BIGINT NOT NULL,
    terrain_type VARCHAR(32) NOT NULL,
    spirit_density INT NOT NULL DEFAULT 50,
    risk_level INT NOT NULL DEFAULT 1,
    controlling_sect_id BIGINT NULL,
    discovered_by_player_id BIGINT NULL,
    special_location_type VARCHAR(64) NOT NULL DEFAULT '',
    special_location_code VARCHAR(96) NOT NULL DEFAULT '',
    resource_tags_json JSON NOT NULL,
    encounter_tags_json JSON NOT NULL,
    generated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_world_tile_xy (x, y),
    INDEX idx_world_tile_region (region_id),
    INDEX idx_world_tile_terrain (terrain_type),
    INDEX idx_world_tile_special (special_location_type),
    CONSTRAINT fk_world_tile_region FOREIGN KEY (region_id) REFERENCES map_region(id),
    CONSTRAINT fk_world_tile_controlling_sect FOREIGN KEY (controlling_sect_id) REFERENCES sect(id),
    CONSTRAINT fk_world_tile_discovered_player FOREIGN KEY (discovered_by_player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_world_tile (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    tile_id BIGINT NOT NULL,
    fog_level VARCHAR(24) NOT NULL DEFAULT 'UNKNOWN',
    first_discovered_at DATETIME NULL,
    fully_explored_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_world_tile (player_id, tile_id),
    INDEX idx_player_world_tile_player (player_id, fog_level),
    CONSTRAINT fk_player_world_tile_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_world_tile_tile FOREIGN KEY (tile_id) REFERENCES world_tile(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_position (
    player_id BIGINT PRIMARY KEY,
    tile_id BIGINT NOT NULL,
    last_moved_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_player_position_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_position_tile FOREIGN KEY (tile_id) REFERENCES world_tile(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
