-- Move the world/exploration systems from tile-backed state to node-backed state.
-- V1-V8 are immutable Flyway history; this version performs the incremental cutover.

ALTER TABLE sect_resource_point
    ADD COLUMN node_id BIGINT NULL AFTER sect_id;

UPDATE sect_resource_point srp
LEFT JOIN map_node mn ON mn.anchor_tile_id = srp.tile_id
SET srp.node_id = COALESCE(mn.id, srp.tile_id)
WHERE srp.node_id IS NULL;

ALTER TABLE player_exploration_session
    ADD COLUMN node_id BIGINT NULL AFTER region_id,
    CHANGE COLUMN tile_context_json node_context_json JSON NULL;

UPDATE player_exploration_session pes
LEFT JOIN map_node mn ON mn.anchor_tile_id = pes.tile_id
LEFT JOIN player_position pp ON pp.player_id = pes.player_id
SET pes.node_id = COALESCE(mn.id, pp.current_node_id, 15001)
WHERE pes.node_id IS NULL;

UPDATE player_position pp
LEFT JOIN map_node current_node ON current_node.anchor_tile_id = pp.tile_id
LEFT JOIN map_node destination_node ON destination_node.anchor_tile_id = pp.destination_tile_id
SET pp.current_node_id = COALESCE(pp.current_node_id, current_node.id, 15001),
    pp.destination_node_id = COALESCE(pp.destination_node_id, destination_node.id)
WHERE pp.current_node_id IS NULL
   OR (pp.destination_tile_id IS NOT NULL AND pp.destination_node_id IS NULL);

UPDATE player_event_chain pec
LEFT JOIN map_node mn ON mn.anchor_tile_id = pec.tile_id
LEFT JOIN player_position pp ON pp.player_id = pec.player_id
SET pec.node_id = COALESCE(pec.node_id, mn.id, pp.current_node_id, 15001)
WHERE pec.node_id IS NULL;

ALTER TABLE secret_realm_template
    CHANGE COLUMN entrance_tile_rule_json entrance_rule_json JSON NOT NULL;

ALTER TABLE player_secret_run
    ADD COLUMN node_id BIGINT NULL AFTER realm_code;

UPDATE player_secret_run psr
LEFT JOIN map_node mn ON mn.anchor_tile_id = psr.tile_id
LEFT JOIN player_position pp ON pp.player_id = psr.player_id
SET psr.node_id = COALESCE(mn.id, pp.current_node_id, 15001)
WHERE psr.node_id IS NULL;

ALTER TABLE sect_resource_point
    DROP FOREIGN KEY fk_sect_resource_point_tile;

ALTER TABLE sect_resource_point
    DROP INDEX uk_sect_resource_tile_name;

ALTER TABLE sect_resource_point
    MODIFY COLUMN node_id BIGINT NOT NULL,
    ADD UNIQUE KEY uk_sect_resource_node_name (sect_id, node_id, resource_name),
    ADD INDEX idx_sect_resource_node (sect_id, node_id),
    DROP COLUMN tile_id;

ALTER TABLE player_exploration_session
    DROP INDEX idx_explore_session_tile;

ALTER TABLE player_exploration_session
    MODIFY COLUMN node_id BIGINT NOT NULL,
    ADD INDEX idx_explore_session_node (node_id, status),
    DROP COLUMN tile_id;

ALTER TABLE player_event_chain
    DROP INDEX idx_player_event_chain_tile;

ALTER TABLE player_event_chain
    MODIFY COLUMN node_id BIGINT NOT NULL,
    DROP COLUMN tile_id;

ALTER TABLE player_secret_run
    DROP INDEX idx_player_secret_run_tile;

ALTER TABLE player_secret_run
    MODIFY COLUMN node_id BIGINT NOT NULL,
    ADD INDEX idx_player_secret_run_node (node_id, status),
    DROP COLUMN tile_id;

ALTER TABLE player_position
    DROP FOREIGN KEY fk_player_position_tile,
    DROP FOREIGN KEY fk_player_position_destination_tile;

ALTER TABLE player_position
    MODIFY COLUMN current_node_id BIGINT NOT NULL,
    DROP COLUMN tile_id,
    DROP COLUMN destination_tile_id;

ALTER TABLE map_node
    DROP FOREIGN KEY fk_map_node_anchor_tile;

ALTER TABLE map_node
    DROP INDEX idx_map_node_anchor_tile;

ALTER TABLE map_node
    DROP COLUMN anchor_tile_id;

UPDATE map_node
SET resource_tags_json = JSON_ARRAY('交易', '丹纹墨价', '行商线索'),
    description = '东荒外围最稳定的散修坊市，适合买卖补给、核对丹纹墨价、打听地志和接触委托。'
WHERE code = 'QINGYUN_MARKET';

UPDATE map_node
SET resource_tags_json = JSON_ARRAY('海盐灵晶', '低阶阵盘', '补给', '行商线索')
WHERE code = 'SALT_MIST_MARKET_NODE';

DROP TABLE IF EXISTS player_world_tile;

DROP TABLE IF EXISTS world_tile;
