ALTER TABLE player_event_chain
    ADD COLUMN node_id BIGINT NULL AFTER player_id,
    ADD INDEX idx_player_event_chain_node (node_id, status);

UPDATE player_event_chain pec
JOIN player_position pp ON pp.player_id = pec.player_id
SET pec.node_id = pp.current_node_id
WHERE pec.node_id IS NULL;

INSERT INTO world_tile (id, x, y, region_id, terrain_type, spirit_density, risk_level, special_location_type, special_location_code, resource_tags_json, encounter_tags_json)
VALUES
    (9404, 21, 4, 2101, 'town', 62, 3, 'TOWN', 'SALT_MIST_MARKET', JSON_ARRAY('海盐灵晶', '低阶阵盘', '补给', '行商线索'), JSON_ARRAY('走私海修'))
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    terrain_type = VALUES(terrain_type),
    spirit_density = VALUES(spirit_density),
    risk_level = VALUES(risk_level),
    special_location_type = VALUES(special_location_type),
    special_location_code = VALUES(special_location_code),
    resource_tags_json = VALUES(resource_tags_json),
    encounter_tags_json = VALUES(encounter_tags_json);

UPDATE map_node
SET anchor_tile_id = 9404,
    resource_tags_json = JSON_ARRAY('海盐灵晶', '低阶阵盘', '补给', '行商线索')
WHERE code = 'SALT_MIST_MARKET_NODE';
