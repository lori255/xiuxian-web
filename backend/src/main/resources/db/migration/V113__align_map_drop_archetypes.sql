-- Align map-node GATHER drops with delve archetypes.
--
-- Real execution and the world UI both read drop_rule(MAP_NODE, GATHER).
-- SET_COLLECT uses the first GATHER item as the repeated fragment reward, so
-- the first item must be a fragment/crystal rather than a generic base material.
-- JACKPOT keeps the base material but gains a low-weight rare slot so "搏稀有"
-- is backed by actual data, not only by extra spirit stones.

-- Demote generic base materials on SET_COLLECT nodes so the fragment/crystal is the first item.
UPDATE drop_rule_item drop_item
JOIN drop_rule rule
  ON rule.id = drop_item.drop_rule_id
 AND rule.owner_type = 'MAP_NODE'
 AND rule.drop_channel = 'GATHER'
JOIN map_node node ON node.id = rule.owner_id
JOIN (
    SELECT 'DROWNED_BELL_REEF_NODE' AS node_code, 'RUIN_SWORD_FRAGMENT' AS item_code
    UNION ALL SELECT 'TIDE_KING_SHRINE_NODE', 'CORE_LIGHT_FRAGMENT'
    UNION ALL SELECT 'SILVER_SAND_BELT_NODE', 'VOID_SOUL_CRYSTAL'
    UNION ALL SELECT 'FALLEN_MAST_RUINS_NODE', 'VOID_SOUL_CRYSTAL'
    UNION ALL SELECT 'BROKEN_STAR_GATE_NODE', 'VOID_SOUL_CRYSTAL'
    UNION ALL SELECT 'YELLOW_SPRING_GATE_NODE', 'VOID_SOUL_CRYSTAL'
) AS set_collect_fix ON set_collect_fix.node_code = node.code
SET drop_item.priority = CASE
        WHEN drop_item.target_code = set_collect_fix.item_code THEN 1
        ELSE GREATEST(drop_item.priority, 10)
    END
WHERE drop_item.target_type = 'ITEM'
  AND drop_item.enabled = 1;

-- Refresh existing channel-rule items when a row already exists.
UPDATE drop_rule_item drop_item
JOIN drop_rule rule
  ON rule.id = drop_item.drop_rule_id
 AND rule.owner_type = 'MAP_NODE'
 AND rule.drop_channel = 'GATHER'
JOIN map_node node ON node.id = rule.owner_id
JOIN item_template item ON item.code = drop_item.target_code
JOIN (
    SELECT 'SET_COLLECT', 'DROWNED_BELL_REEF_NODE', 'RUIN_SWORD_FRAGMENT', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'TIDE_KING_SHRINE_NODE', 'CORE_LIGHT_FRAGMENT', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'SILVER_SAND_BELT_NODE', 'VOID_SOUL_CRYSTAL', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'FALLEN_MAST_RUINS_NODE', 'VOID_SOUL_CRYSTAL', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'BROKEN_STAR_GATE_NODE', 'VOID_SOUL_CRYSTAL', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'YELLOW_SPRING_GATE_NODE', 'VOID_SOUL_CRYSTAL', 100, 1, 1, 1
    UNION ALL SELECT 'JACKPOT', 'MIST_FOREST_NODE', 'PURE_JADE_MARROW', 18, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'FROST_MOSS_VALLEY_NODE', 'MYSTIC_ICE_CORE', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'FLAME_WASTE_EDGE_NODE', 'ASH_HEART_CINDER', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'CORAL_RIFT_GATE_NODE', 'WATER_PATTERN_PEARL', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'WHITE_BEAST_HUNTING_GROUND_NODE', 'MYSTIC_ICE_CORE', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'LAVA_BONE_FIELD_NODE', 'ASH_HEART_CINDER', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'EARTHFIRE_FORGE_NODE', 'ASH_HEART_CINDER', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'SCARLET_FLAME_RIDGE_NODE', 'ASH_HEART_CINDER', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'THUNDER_EDGE_STEPPE_NODE', 'LIGHTNING_MARROW', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'THUNDER_TRIAL_ALTAR_NODE', 'LIGHTNING_MARROW', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'MOON_TIDE_REEF_NODE', 'WATER_PATTERN_PEARL', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'NETHER_RIVER_SHOAL_NODE', 'VOID_SOUL_CRYSTAL', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'WHITE_BONE_PLAIN_NODE', 'VOID_SOUL_CRYSTAL', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'KING_OF_GHOSTS_TERRACE_NODE', 'VOID_SOUL_CRYSTAL', 12, 2, 1, 1
) AS fix(archetype_code, node_code, item_code, weight, priority, quantity_min, quantity_max)
  ON fix.node_code = node.code
 AND fix.item_code = drop_item.target_code
SET drop_item.target_id = item.id,
    drop_item.weight = fix.weight,
    drop_item.quantity_min = fix.quantity_min,
    drop_item.quantity_max = fix.quantity_max,
    drop_item.priority = fix.priority,
    drop_item.enabled = 1;

-- Insert missing channel-rule items for the active execution path.
INSERT INTO drop_rule_item (
    id,
    drop_rule_id,
    target_type,
    target_id,
    target_code,
    probability,
    weight,
    quantity_min,
    quantity_max,
    priority,
    enabled
)
SELECT 6800000000000000000 + ROW_NUMBER() OVER (ORDER BY rule.id, item.id),
       rule.id,
       'ITEM',
       item.id,
       item.code,
       NULL,
       fix.weight,
       fix.quantity_min,
       fix.quantity_max,
       fix.priority,
       1
FROM (
    SELECT 'SET_COLLECT', 'DROWNED_BELL_REEF_NODE', 'RUIN_SWORD_FRAGMENT', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'TIDE_KING_SHRINE_NODE', 'CORE_LIGHT_FRAGMENT', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'SILVER_SAND_BELT_NODE', 'VOID_SOUL_CRYSTAL', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'FALLEN_MAST_RUINS_NODE', 'VOID_SOUL_CRYSTAL', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'BROKEN_STAR_GATE_NODE', 'VOID_SOUL_CRYSTAL', 100, 1, 1, 1
    UNION ALL SELECT 'SET_COLLECT', 'YELLOW_SPRING_GATE_NODE', 'VOID_SOUL_CRYSTAL', 100, 1, 1, 1
    UNION ALL SELECT 'JACKPOT', 'MIST_FOREST_NODE', 'PURE_JADE_MARROW', 18, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'FROST_MOSS_VALLEY_NODE', 'MYSTIC_ICE_CORE', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'FLAME_WASTE_EDGE_NODE', 'ASH_HEART_CINDER', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'CORAL_RIFT_GATE_NODE', 'WATER_PATTERN_PEARL', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'WHITE_BEAST_HUNTING_GROUND_NODE', 'MYSTIC_ICE_CORE', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'LAVA_BONE_FIELD_NODE', 'ASH_HEART_CINDER', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'EARTHFIRE_FORGE_NODE', 'ASH_HEART_CINDER', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'SCARLET_FLAME_RIDGE_NODE', 'ASH_HEART_CINDER', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'THUNDER_EDGE_STEPPE_NODE', 'LIGHTNING_MARROW', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'THUNDER_TRIAL_ALTAR_NODE', 'LIGHTNING_MARROW', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'MOON_TIDE_REEF_NODE', 'WATER_PATTERN_PEARL', 20, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'NETHER_RIVER_SHOAL_NODE', 'VOID_SOUL_CRYSTAL', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'WHITE_BONE_PLAIN_NODE', 'VOID_SOUL_CRYSTAL', 12, 2, 1, 1
    UNION ALL SELECT 'JACKPOT', 'KING_OF_GHOSTS_TERRACE_NODE', 'VOID_SOUL_CRYSTAL', 12, 2, 1, 1
) AS fix(archetype_code, node_code, item_code, weight, priority, quantity_min, quantity_max)
JOIN map_node node ON node.code = fix.node_code
JOIN drop_rule rule
  ON rule.owner_type = 'MAP_NODE'
 AND rule.owner_id = node.id
 AND rule.drop_channel = 'GATHER'
JOIN item_template item ON item.code = fix.item_code
WHERE NOT EXISTS (
    SELECT 1
    FROM drop_rule_item existing_item
    WHERE existing_item.drop_rule_id = rule.id
      AND existing_item.target_type = 'ITEM'
      AND existing_item.target_code = item.code
);
