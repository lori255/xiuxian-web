CREATE TABLE IF NOT EXISTS map_node (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    region_id BIGINT NOT NULL,
    anchor_tile_id BIGINT NULL,
    name VARCHAR(64) NOT NULL,
    node_type VARCHAR(32) NOT NULL,
    parent_code VARCHAR(64) NOT NULL DEFAULT '',
    continent_name VARCHAR(64) NOT NULL,
    zone_name VARCHAR(64) NOT NULL,
    danger_level INT NOT NULL DEFAULT 0,
    spirit_density INT NOT NULL DEFAULT 0,
    resource_tags_json JSON NOT NULL,
    encounter_tags_json JSON NOT NULL,
    unlock_rule_json JSON NOT NULL,
    description VARCHAR(255) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_map_node_region (region_id, enabled),
    INDEX idx_map_node_zone (continent_name, zone_name, enabled),
    INDEX idx_map_node_anchor_tile (anchor_tile_id),
    CONSTRAINT fk_map_node_region FOREIGN KEY (region_id) REFERENCES map_region(id),
    CONSTRAINT fk_map_node_anchor_tile FOREIGN KEY (anchor_tile_id) REFERENCES world_tile(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS map_route (
    id BIGINT PRIMARY KEY,
    from_node_id BIGINT NOT NULL,
    to_node_id BIGINT NOT NULL,
    route_type VARCHAR(32) NOT NULL DEFAULT 'FLYING',
    travel_seconds INT NOT NULL DEFAULT 0,
    spirit_stone_cost INT NOT NULL DEFAULT 0,
    min_realm VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    unlock_rule_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_map_route_pair (from_node_id, to_node_id),
    INDEX idx_map_route_to_node (to_node_id, enabled),
    CONSTRAINT fk_map_route_from_node FOREIGN KEY (from_node_id) REFERENCES map_node(id),
    CONSTRAINT fk_map_route_to_node FOREIGN KEY (to_node_id) REFERENCES map_node(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_node_discovery (
    player_id BIGINT NOT NULL,
    node_id BIGINT NOT NULL,
    discovery_level VARCHAR(24) NOT NULL DEFAULT 'DISCOVERED',
    explore_depth INT NOT NULL DEFAULT 0,
    unlock_source VARCHAR(64) NOT NULL DEFAULT 'SYSTEM',
    discovered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_visited_at DATETIME NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (player_id, node_id),
    INDEX idx_player_node_discovery_node (node_id, discovery_level),
    CONSTRAINT fk_player_node_discovery_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_node_discovery_node FOREIGN KEY (node_id) REFERENCES map_node(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE player_position
    ADD COLUMN current_node_id BIGINT NULL AFTER tile_id,
    ADD INDEX idx_player_position_node (current_node_id),
    ADD CONSTRAINT fk_player_position_node FOREIGN KEY (current_node_id) REFERENCES map_node(id);

INSERT INTO map_node (id, code, region_id, anchor_tile_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, resource_tags_json, encounter_tags_json, unlock_rule_json, description, sort_order, enabled)
VALUES
    (15001, 'QINGYUN_MARKET', 2001, NULL, '青云坊', 'MARKET', '', '东荒', '青云平原', 1, 45, JSON_ARRAY('交易'), JSON_ARRAY(), JSON_OBJECT('default', true), '东荒外围最稳定的散修坊市，适合买卖补给、打听地志和接触委托。', 10, 1),
    (15002, 'OUTER_SECT_HILL_NODE', 2001, NULL, '外门山坡', 'FIELD', '', '东荒', '青云平原', 1, 52, JSON_ARRAY('杂项材料'), JSON_ARRAY(), JSON_OBJECT('default', true), '新入道者常驻足的山坡，残留旧剑痕和基础修行线索。', 20, 1),
    (15003, 'SPIRIT_FIELD_NODE', 2002, NULL, '百草灵田', 'HERB_FIELD', '', '东荒', '青云平原', 2, 72, JSON_ARRAY('灵草', '木系材料'), JSON_ARRAY('灵田守卫'), JSON_OBJECT('default', true), '灵气温和的药田，凝露草、药性情报和宗门资源点都从这里展开。', 30, 1),
    (15004, 'MIST_FOREST_NODE', 2003, NULL, '迷雾林', 'FOREST', '', '东荒', '落日山脉', 4, 64, JSON_ARRAY('灵草', '妖兽材料'), JSON_ARRAY('山林妖兽'), JSON_OBJECT('default', true), '雾气遮蔽神识的林地，适合追踪、采药和验证探索补给。', 40, 1),
    (15005, 'ANCIENT_RUINS_NODE', 2005, NULL, '断碑遗迹', 'RUINS', '', '东荒', '落日山脉', 5, 58, JSON_ARRAY('遗迹残片'), JSON_ARRAY('遗迹剑影'), JSON_OBJECT('intelRequired', false), '残碑下仍有剑鸣回荡，事件链、秘境入口和战斗试炼会在这里交汇。', 50, 1),
    (15006, 'CAVE_ABODE_NODE', 2004, NULL, '临时洞府', 'CAVE', '', '东荒', '青云平原', 0, 60, JSON_ARRAY('洞府灵机'), JSON_ARRAY(), JSON_OBJECT('default', true), '可用于闭关、设施整备和派遣回收的临时洞府。', 60, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_id = VALUES(region_id),
    node_type = VALUES(node_type),
    continent_name = VALUES(continent_name),
    zone_name = VALUES(zone_name),
    danger_level = VALUES(danger_level),
    spirit_density = VALUES(spirit_density),
    resource_tags_json = VALUES(resource_tags_json),
    encounter_tags_json = VALUES(encounter_tags_json),
    unlock_rule_json = VALUES(unlock_rule_json),
    description = VALUES(description),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled)
VALUES
    (15101, 15001, 15002, 'FLYING', 0, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15102, 15002, 15001, 'FLYING', 0, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15103, 15001, 15003, 'FLYING', 15, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15104, 15003, 15001, 'FLYING', 15, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15105, 15003, 15004, 'FLYING', 30, 2, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15106, 15004, 15003, 'FLYING', 30, 2, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15107, 15004, 15005, 'FLYING', 45, 4, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15108, 15005, 15004, 'FLYING', 45, 4, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15109, 15001, 15006, 'FLYING', 0, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15110, 15006, 15001, 'FLYING', 0, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15111, 15006, 15003, 'FLYING', 15, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15112, 15003, 15006, 'FLYING', 15, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1)
ON DUPLICATE KEY UPDATE
    route_type = VALUES(route_type),
    travel_seconds = VALUES(travel_seconds),
    spirit_stone_cost = VALUES(spirit_stone_cost),
    min_realm = VALUES(min_realm),
    unlock_rule_json = VALUES(unlock_rule_json),
    enabled = VALUES(enabled);
