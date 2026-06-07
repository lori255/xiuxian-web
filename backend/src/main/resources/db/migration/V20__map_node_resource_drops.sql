ALTER TABLE map_node
    ADD COLUMN resource_drop_json JSON NULL AFTER resource_tags_json;

UPDATE map_node
SET resource_drop_json = CASE
    WHEN code = 'CORE_LIGHT_DAIS_NODE' THEN JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'name', '丹光碎片', 'quantity', 1))
    WHEN node_type IN ('HERB_FIELD', 'FOREST')
        OR JSON_SEARCH(resource_tags_json, 'one', '%灵草%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%木%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%药%') IS NOT NULL
        THEN JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'name', '凝露草', 'quantity', CASE WHEN node_type = 'HERB_FIELD' THEN 2 ELSE 1 END))
    WHEN node_type = 'MINE'
        OR JSON_SEARCH(resource_tags_json, 'one', '%矿%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%炼器%') IS NOT NULL
        THEN JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'name', '黑铁矿', 'quantity', CASE WHEN node_type = 'MINE' THEN 2 ELSE 1 END))
    WHEN node_type IN ('FERRY', 'REEF')
        OR JSON_SEARCH(resource_tags_json, 'one', '%水系%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%灵贝%') IS NOT NULL
        THEN JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'name', '水灵贝', 'quantity', 1))
    WHEN node_type = 'RUINS'
        OR JSON_SEARCH(resource_tags_json, 'one', '%残页%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%遗迹%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%剑片%') IS NOT NULL
        THEN JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'name', '遗迹剑片', 'quantity', 1))
    WHEN node_type IN ('WASTELAND', 'VOLCANO')
        OR JSON_SEARCH(resource_tags_json, 'one', '%火系%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%兽骨%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%炎%') IS NOT NULL
        THEN JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'name', '炎骨片', 'quantity', 1))
    WHEN JSON_SEARCH(resource_tags_json, 'one', '%行商%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%墨%') IS NOT NULL
        OR JSON_SEARCH(resource_tags_json, 'one', '%符%') IS NOT NULL
        THEN JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'name', '咸灵墨', 'quantity', 1))
    WHEN JSON_LENGTH(resource_tags_json) > 0
        THEN JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'name', '凝露草', 'quantity', 1))
    ELSE JSON_ARRAY()
END
WHERE enabled = 1;
