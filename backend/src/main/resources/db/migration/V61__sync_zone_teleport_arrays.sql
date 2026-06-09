-- 每个地界至少保留一个传送阵。
-- 若某个 continent_name + zone_name 没有任何传送阵，则选择威胁度最低的地点。
-- 威胁度相同：枢纽类型优先，其次灵气更高，再按 sort_order/id 稳定兜底。

UPDATE map_node candidate
JOIN (
    SELECT ranked.id
    FROM (
        SELECT node.id,
            ROW_NUMBER() OVER (
                PARTITION BY node.continent_name, node.zone_name
                ORDER BY
                    node.danger_level ASC,
                    CASE
                        WHEN node.node_type IN ('MARKET', 'PORT', 'FERRY', 'SECT', 'SKY_CITY') THEN 0
                        WHEN node.node_type IN ('TOWN', 'CAVE', 'HERB_FIELD', 'MINE', 'RUINS') THEN 1
                        ELSE 2
                    END,
                    node.spirit_density DESC,
                    node.sort_order ASC,
                    node.id ASC
            ) AS row_num
        FROM map_node node
        LEFT JOIN (
            SELECT continent_name, zone_name, COUNT(*) AS teleport_count
            FROM map_node
            WHERE enabled = 1 AND has_teleport = 1
            GROUP BY continent_name, zone_name
        ) existing_zone
            ON existing_zone.continent_name = node.continent_name
            AND existing_zone.zone_name = node.zone_name
        WHERE node.enabled = 1
            AND COALESCE(existing_zone.teleport_count, 0) = 0
    ) ranked
    WHERE ranked.row_num = 1
) chosen ON chosen.id = candidate.id
SET candidate.has_teleport = 1;
