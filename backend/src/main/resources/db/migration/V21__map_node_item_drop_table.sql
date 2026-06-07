CREATE TABLE IF NOT EXISTS map_node_item_drop (
    id BIGINT PRIMARY KEY,
    map_node_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    drop_type VARCHAR(32) NOT NULL DEFAULT 'GATHER',
    quantity_min INT NOT NULL DEFAULT 1,
    quantity_max INT NOT NULL DEFAULT 1,
    weight INT NOT NULL DEFAULT 100,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_map_node_item_drop (map_node_id, item_template_id, drop_type),
    INDEX idx_map_node_item_drop_item (item_template_id, enabled),
    CONSTRAINT fk_map_node_item_drop_node FOREIGN KEY (map_node_id) REFERENCES map_node(id),
    CONSTRAINT fk_map_node_item_drop_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mapped.map_node_id, mapped.map_node_id, item.id, 'GATHER', mapped.quantity, mapped.quantity, 100, 1
FROM (
    SELECT mn.id AS map_node_id,
           CASE
               WHEN mn.code = 'CORE_LIGHT_DAIS_NODE' THEN 'CORE_LIGHT_FRAGMENT'
               WHEN mn.node_type IN ('HERB_FIELD', 'FOREST')
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%灵草%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%木%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%药%') IS NOT NULL THEN 'SPIRIT_HERB'
               WHEN mn.node_type = 'MINE'
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%矿%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%炼器%') IS NOT NULL THEN 'BLACK_IRON_ORE'
               WHEN mn.node_type IN ('FERRY', 'REEF')
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%水系%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%灵贝%') IS NOT NULL THEN 'WATER_SPIRIT_SHELL'
               WHEN mn.node_type = 'RUINS'
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%残页%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%遗迹%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%剑片%') IS NOT NULL THEN 'RUIN_SWORD_FRAGMENT'
               WHEN mn.node_type IN ('WASTELAND', 'VOLCANO')
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%火系%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%兽骨%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%炎%') IS NOT NULL THEN 'FIRE_BONE_CHIP'
               WHEN JSON_SEARCH(mn.resource_tags_json, 'one', '%行商%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%墨%') IS NOT NULL
                    OR JSON_SEARCH(mn.resource_tags_json, 'one', '%符%') IS NOT NULL THEN 'BRINE_SPIRIT_INK'
               WHEN JSON_LENGTH(mn.resource_tags_json) > 0 THEN 'SPIRIT_HERB'
               ELSE NULL
           END AS item_code,
           CASE WHEN mn.node_type IN ('HERB_FIELD', 'MINE') THEN 2 ELSE 1 END AS quantity
    FROM map_node mn
    WHERE mn.enabled = 1
) mapped
JOIN item_template item ON item.code = mapped.item_code
WHERE mapped.item_code IS NOT NULL
ON DUPLICATE KEY UPDATE
    quantity_min = VALUES(quantity_min),
    quantity_max = VALUES(quantity_max),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

ALTER TABLE map_node
    DROP COLUMN resource_drop_json;
