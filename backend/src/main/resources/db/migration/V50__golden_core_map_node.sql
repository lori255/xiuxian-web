INSERT INTO map_node (id, code, region_id, anchor_tile_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, resource_tags_json, encounter_tags_json, unlock_rule_json, description, sort_order, enabled)
VALUES
    (15010, 'CORE_LIGHT_DAIS_NODE', 2005, NULL, '金丹照影台', 'RUINS', 'ANCIENT_RUINS_NODE', '东荒', '落日山脉', 8, 82, JSON_ARRAY('丹光碎片', '金丹材料', '遗迹剑意'), JSON_ARRAY('丹光照影', '金影试压'), JSON_OBJECT('minRealm', 'GOLDEN_CORE', 'realmStage', 'earlyCore'), '断碑遗迹深处的金丹照影台，金丹初成者可在此收拢丹光、试压灵威，并把丹光碎片带回炼丹与炼器。', 70, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_id = VALUES(region_id),
    node_type = VALUES(node_type),
    parent_code = VALUES(parent_code),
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
    (15125, 15005, 15010, 'FLYING', 35, 12, 'GOLDEN_CORE', JSON_OBJECT('minRealm', 'GOLDEN_CORE', 'requires', '金丹初成'), 1),
    (15126, 15010, 15005, 'FLYING', 35, 12, 'GOLDEN_CORE', JSON_OBJECT('minRealm', 'GOLDEN_CORE', 'requires', '金丹初成'), 1)
ON DUPLICATE KEY UPDATE
    route_type = VALUES(route_type),
    travel_seconds = VALUES(travel_seconds),
    spirit_stone_cost = VALUES(spirit_stone_cost),
    min_realm = VALUES(min_realm),
    unlock_rule_json = VALUES(unlock_rule_json),
    enabled = VALUES(enabled);
