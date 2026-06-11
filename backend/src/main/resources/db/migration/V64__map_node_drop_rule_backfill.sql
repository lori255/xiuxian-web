-- ============================================================
-- 阶段 3.3：地图节点掉落规则回填
--
-- 背景：
-- - drop_rule / drop_rule_item 已在 V63 建表。
-- - 本阶段只把 map_node_item_drop 回填为 owner_type = MAP_NODE 的来源展示规则。
-- - 不删除 map_node_item_drop，不切换地图/探索实际掉落执行。
-- - map_node_item_drop.drop_type 暂不迁移；切换实际执行前需补 drop_channel/drop_type 或规则组设计。
-- ============================================================

-- 为还没有 MAP_NODE 掉落规则的地图节点初始化默认规则。
INSERT INTO drop_rule (
    id,
    owner_type,
    owner_id,
    owner_code,
    name,
    drop_mode,
    roll_count_min,
    roll_count_max,
    priority,
    enabled
)
SELECT
    6400000000000000000 + ROW_NUMBER() OVER (ORDER BY node.id) AS id,
    'MAP_NODE' AS owner_type,
    node.id AS owner_id,
    node.code AS owner_code,
    CONCAT(node.name, ' 掉落') AS name,
    'WEIGHTED' AS drop_mode,
    1 AS roll_count_min,
    1 AS roll_count_max,
    node.sort_order AS priority,
    node.enabled AS enabled
FROM map_node node
WHERE EXISTS (
    SELECT 1
    FROM map_node_item_drop legacy_drop
    WHERE legacy_drop.map_node_id = node.id
)
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule existing_rule
      WHERE existing_rule.owner_type = 'MAP_NODE'
        AND existing_rule.owner_id = node.id
  );

-- 从 map_node_item_drop 初始化 MAP_NODE 掉落项。
-- 旧表只有物品外键和 weight，没有概率；因此 probability 保持 NULL，weight 原样迁移。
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
SELECT
    6410000000000000000 + ROW_NUMBER() OVER (ORDER BY rule.id, legacy_drop.id) AS id,
    rule.id AS drop_rule_id,
    'ITEM' AS target_type,
    item.id AS target_id,
    item.code AS target_code,
    NULL AS probability,
    legacy_drop.weight AS weight,
    legacy_drop.quantity_min AS quantity_min,
    legacy_drop.quantity_max AS quantity_max,
    ROW_NUMBER() OVER (PARTITION BY rule.id ORDER BY legacy_drop.weight DESC, legacy_drop.id) AS priority,
    legacy_drop.enabled AS enabled
FROM map_node_item_drop legacy_drop
JOIN map_node node ON node.id = legacy_drop.map_node_id
JOIN item_template item ON item.id = legacy_drop.item_template_id
JOIN drop_rule rule
  ON rule.owner_type = 'MAP_NODE'
 AND rule.owner_id = node.id
WHERE NOT EXISTS (
    SELECT 1
    FROM drop_rule_item existing_item
    WHERE existing_item.drop_rule_id = rule.id
      AND existing_item.target_type = 'ITEM'
      AND existing_item.target_code = item.code
      AND existing_item.quantity_min = legacy_drop.quantity_min
      AND existing_item.quantity_max = legacy_drop.quantity_max
      AND COALESCE(existing_item.weight, -1) = COALESCE(legacy_drop.weight, -1)
      AND existing_item.probability IS NULL
);
