DELETE FROM map_node_item_drop
WHERE id BETWEEN 170000 AND 179999;

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'SPIRIT_HERB'
WHERE mn.code IN (
    'OUTER_SECT_HILL_NODE', 'MIST_FOREST_NODE', 'CAVE_ABODE_NODE', 'BLUE_REED_SHOAL_NODE', 'MERFOLK_OUTER_PORT_NODE', 'PEARL_LEDGER_HALL_NODE',
    'SNOWPINE_GATE_NODE', 'FROST_MOSS_VALLEY_NODE', 'MIRROR_ICE_LAKE_NODE', 'AURORA_COLD_POOL_NODE', 'BEIMING_COLD_MARKET_NODE',
    'RED_SKY_ASH_PORT_NODE', 'LAVA_BONE_FIELD_NODE', 'THUNDER_EDGE_STEPPE_NODE', 'THUNDER_TRIAL_ALTAR_NODE', 'SKY_ANVIL_TERRACE_NODE',
    'STAR_SAND_OUTPOST_NODE', 'SILVER_SAND_BELT_NODE', 'STAR_WHALE_GRAVE_NODE', 'FALLEN_MAST_RUINS_NODE', 'ANCIENT_STAR_DOCK_NODE',
    'SKY_VEIL_GATE_MARKET_NODE', 'BROKEN_STAR_GATE_NODE', 'VOID_TIDE_OBSERVATORY_NODE', 'SOUL_LAMP_WHARF_NODE', 'ASH_REED_MARSH_NODE',
    'NETHER_RIVER_SHOAL_NODE', 'YELLOW_SPRING_GATE_NODE', 'FORGOTTEN_MARKET_NODE', 'KING_OF_GHOSTS_TERRACE_NODE'
)
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 2, 2, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'SPIRIT_HERB'
WHERE mn.code IN ('SPIRIT_FIELD_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'BRINE_SPIRIT_INK'
WHERE mn.code IN ('QINGYUN_MARKET', 'SALT_MIST_MARKET_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'RUIN_SWORD_FRAGMENT'
WHERE mn.code IN ('ANCIENT_RUINS_NODE', 'COLD_PALACE_OUTER_WALL_NODE', 'ICE_SOUL_STELE_NODE', 'VOID_COMPASS_PLATFORM_NODE', 'UNDERWORLD_ARCHIVE_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'WATER_SPIRIT_SHELL'
WHERE mn.code IN (
    'QINGXI_FERRY_NODE', 'TIDE_SOUND_PORT_NODE', 'MOON_TIDE_COVE_NODE', 'TIDE_KING_SHRINE_NODE', 'BLACK_ICE_FERRY_NODE',
    'FROST_STAR_PASS_NODE', 'STORMLIGHT_GATE_NODE', 'MOON_TIDE_REEF_NODE', 'NETHER_STAR_BEACON_NODE', 'GHOST_MIST_OUTER_FERRY_NODE'
)
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 2, 2, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'BLACK_IRON_ORE'
WHERE mn.code IN ('BLACKSTONE_MINE_NODE', 'DEEP_CURRENT_MINE_NODE', 'GLACIER_CRACK_MINE_NODE', 'CLOUD_IRON_MINE_NODE', 'METEOR_CORE_MINE_NODE', 'SOUL_CRYSTAL_MINE_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'BLACK_IRON_ORE'
WHERE mn.code IN ('CORAL_RIFT_GATE_NODE', 'DROWNED_BELL_REEF_NODE', 'EARTHFIRE_FORGE_NODE', 'SCARLET_FLAME_RIDGE_NODE', 'CLOUD_FORGE_OUTER_MARKET_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'FIRE_BONE_CHIP'
WHERE mn.code IN ('FLAME_WASTE_EDGE_NODE', 'WHITE_BEAST_HUNTING_GROUND_NODE', 'WHITE_BONE_PLAIN_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'CORE_LIGHT_FRAGMENT'
WHERE mn.code IN ('CORE_LIGHT_DAIS_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);
