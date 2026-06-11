-- ============================================================
-- 阶段 3.9：drop_rule 通道建模
--
-- 背景：
-- - V63/V64 已建立 NPC / MAP_NODE 掉落规则，但 MAP_NODE 仍是混合规则，无法区分 GATHER / SKILL_MANUAL。
-- - 本阶段只补结构化通道表达和数据修正，不切换地图/探索实际掉落执行。
-- - 迁移只初始化缺失数据，不覆盖人工调整过的 channel rule。
-- ============================================================

ALTER TABLE drop_rule
ADD COLUMN drop_channel VARCHAR(32) NULL COMMENT '掉落通道：BATTLE/GATHER/SKILL_MANUAL/LEGACY_MIXED 等' AFTER drop_mode;

ALTER TABLE drop_rule
ADD KEY idx_drop_rule_owner_channel (owner_type, owner_id, drop_channel, enabled);

-- NPC 规则统一标记为 BATTLE。
UPDATE drop_rule
SET drop_channel = 'BATTLE'
WHERE owner_type = 'NPC'
  AND (drop_channel IS NULL OR drop_channel <> 'BATTLE');

-- V64 的 MAP_NODE 混合规则降级为迁移残留，避免和新的 channel rule 冲突。
UPDATE drop_rule
SET drop_channel = 'LEGACY_MIXED',
    enabled = 0
WHERE owner_type = 'MAP_NODE'
  AND (drop_channel IS NULL OR drop_channel <> 'LEGACY_MIXED' OR enabled <> 0);

-- 为缺失的 MAP_NODE channel rule 创建新规则。
INSERT INTO drop_rule (
    id,
    owner_type,
    owner_id,
    owner_code,
    name,
    drop_mode,
    drop_channel,
    roll_count_min,
    roll_count_max,
    priority,
    enabled
)
SELECT DISTINCT
    6600000000000000000 + (node.id * 10) + CASE legacy_drop.drop_type
        WHEN 'GATHER' THEN 1
        WHEN 'SKILL_MANUAL' THEN 2
        ELSE 9
    END AS id,
    'MAP_NODE' AS owner_type,
    node.id AS owner_id,
    node.code AS owner_code,
    CONCAT(node.name, ' ', legacy_drop.drop_type, ' 掉落') AS name,
    'WEIGHTED' AS drop_mode,
    legacy_drop.drop_type AS drop_channel,
    1 AS roll_count_min,
    1 AS roll_count_max,
    node.sort_order AS priority,
    node.enabled AS enabled
FROM map_node_item_drop legacy_drop
JOIN map_node node ON node.id = legacy_drop.map_node_id
WHERE legacy_drop.drop_type IN ('GATHER', 'SKILL_MANUAL')
  AND EXISTS (
      SELECT 1
      FROM map_node_item_drop legacy_exist
      WHERE legacy_exist.map_node_id = legacy_drop.map_node_id
        AND legacy_exist.drop_type = legacy_drop.drop_type
  )
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule existing_rule
      WHERE existing_rule.owner_type = 'MAP_NODE'
        AND existing_rule.owner_id = node.id
        AND existing_rule.drop_channel = legacy_drop.drop_type
  );

-- 为新 MAP_NODE channel rule 初始化掉落条目。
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
    6610000000000000000 + ROW_NUMBER() OVER (ORDER BY rule.id, legacy_drop.id) AS id,
    rule.id AS drop_rule_id,
    'ITEM' AS target_type,
    item.id AS target_id,
    item.code AS target_code,
    NULL AS probability,
    legacy_drop.weight AS weight,
    legacy_drop.quantity_min AS quantity_min,
    legacy_drop.quantity_max AS quantity_max,
    ROW_NUMBER() OVER (
        PARTITION BY rule.id
        ORDER BY legacy_drop.weight DESC, legacy_drop.id
    ) AS priority,
    legacy_drop.enabled AS enabled
FROM map_node_item_drop legacy_drop
JOIN map_node node ON node.id = legacy_drop.map_node_id
JOIN item_template item ON item.id = legacy_drop.item_template_id
JOIN drop_rule rule
  ON rule.owner_type = 'MAP_NODE'
 AND rule.owner_id = node.id
 AND rule.drop_channel = legacy_drop.drop_type
WHERE legacy_drop.drop_type IN ('GATHER', 'SKILL_MANUAL')
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule_item existing_item
      WHERE existing_item.drop_rule_id = rule.id
        AND existing_item.target_type = 'ITEM'
        AND existing_item.target_code = item.code
        AND existing_item.quantity_min = legacy_drop.quantity_min
        AND existing_item.quantity_max = legacy_drop.quantity_max
        AND COALESCE(existing_item.weight, -1) = COALESCE(legacy_drop.weight, -1)
        AND COALESCE(existing_item.enabled, 0) = COALESCE(legacy_drop.enabled, 0)
  );
