-- 阶段 4.1：地图节点旧 map_node_item_drop 到 drop_rule/drop_rule_item 覆盖率校验
--
-- 目的：
-- 1. 统计旧 map_node_item_drop enabled 数据总量和 drop_type 分布。
-- 2. 统计新 drop_rule/drop_rule_item 中 MAP_NODE + drop_channel 数据分布。
-- 3. 找出旧表 enabled 记录中尚未被新表按 owner/channel/item 覆盖的数据。
-- 4. 找出新表 MAP_NODE ITEM 中 target_id 为空或无法关联 enabled item_template 的数据。
-- 5. 确认 3.3 遗留 LEGACY_MIXED 规则保持 disabled，不参与执行。
--
-- 说明：
-- - 本 SQL 只用于校验，不修改数据。
-- - MySQL 8 可执行。
-- - 4.1 不删除旧表；缺失项需要先作为数据清理任务记录。

SELECT '1. enabled map_node_item_drop total' AS check_name;

SELECT COUNT(*) AS enabled_legacy_rows
FROM map_node_item_drop d
JOIN item_template i ON i.id = d.item_template_id
WHERE d.enabled = 1
  AND i.enabled = 1;

SELECT '2. enabled map_node_item_drop by drop_type' AS check_name;

SELECT
    d.drop_type,
    COUNT(*) AS enabled_legacy_rows
FROM map_node_item_drop d
JOIN item_template i ON i.id = d.item_template_id
WHERE d.enabled = 1
  AND i.enabled = 1
GROUP BY d.drop_type
ORDER BY d.drop_type;

SELECT '3. enabled MAP_NODE drop_rule/drop_rule_item by channel' AS check_name;

SELECT
    r.drop_channel,
    r.enabled AS rule_enabled,
    i.enabled AS item_enabled,
    COUNT(*) AS rule_item_rows
FROM drop_rule r
JOIN drop_rule_item i ON i.drop_rule_id = r.id
WHERE r.owner_type = 'MAP_NODE'
  AND i.target_type = 'ITEM'
GROUP BY r.drop_channel, r.enabled, i.enabled
ORDER BY r.drop_channel, r.enabled, i.enabled;

SELECT '4. enabled legacy map_node_item_drop rows not covered by enabled drop_rule_item' AS check_name;

SELECT
    d.id AS legacy_drop_id,
    d.map_node_id,
    n.code AS map_node_code,
    n.name AS map_node_name,
    d.drop_type,
    i.code AS item_code,
    i.name AS item_name,
    d.quantity_min,
    d.quantity_max,
    d.weight
FROM map_node_item_drop d
JOIN item_template i ON i.id = d.item_template_id
LEFT JOIN map_node n ON n.id = d.map_node_id
WHERE d.enabled = 1
  AND i.enabled = 1
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule r
      JOIN drop_rule_item ri ON ri.drop_rule_id = r.id
      WHERE r.owner_type = 'MAP_NODE'
        AND r.owner_id = d.map_node_id
        AND r.drop_channel = d.drop_type
        AND r.enabled = 1
        AND ri.enabled = 1
        AND ri.target_type = 'ITEM'
        AND ri.target_code = i.code
  )
ORDER BY d.map_node_id, d.drop_type, i.code;

SELECT '5. enabled MAP_NODE drop_rule ITEM rows with null target_id or disabled/missing item_template' AS check_name;

SELECT
    r.id AS drop_rule_id,
    r.owner_id,
    r.owner_code,
    r.drop_channel,
    ri.id AS drop_rule_item_id,
    ri.target_id,
    ri.target_code,
    item.enabled AS item_enabled
FROM drop_rule r
JOIN drop_rule_item ri ON ri.drop_rule_id = r.id
LEFT JOIN item_template item ON item.id = ri.target_id
WHERE r.owner_type = 'MAP_NODE'
  AND r.enabled = 1
  AND ri.enabled = 1
  AND ri.target_type = 'ITEM'
  AND (
      ri.target_id IS NULL
      OR item.id IS NULL
      OR item.enabled <> 1
  )
ORDER BY r.owner_id, r.drop_channel, ri.target_code;

SELECT '6. LEGACY_MIXED MAP_NODE rules should remain disabled' AS check_name;

SELECT
    r.enabled,
    COUNT(*) AS legacy_mixed_rules
FROM drop_rule r
WHERE r.owner_type = 'MAP_NODE'
  AND r.drop_channel = 'LEGACY_MIXED'
GROUP BY r.enabled
ORDER BY r.enabled;

SELECT '7. enabled LEGACY_MIXED MAP_NODE rules - should be empty' AS check_name;

SELECT r.id, r.owner_id, r.owner_code, r.name
FROM drop_rule r
WHERE r.owner_type = 'MAP_NODE'
  AND r.drop_channel = 'LEGACY_MIXED'
  AND r.enabled = 1
ORDER BY r.owner_id;
