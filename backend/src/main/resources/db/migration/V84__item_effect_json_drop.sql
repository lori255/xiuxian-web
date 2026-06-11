-- V84: effect_json 执行迁移完成，删列前的最终回填与字段清理

-- 1) battleSupply 补充规则（2 个 TALISMAN 的 {"battleSupply": "RETREAT_GUARD"}）
INSERT IGNORE INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled)
SELECT
    FLOOR(7400000000000000000 + (ROW_NUMBER() OVER (ORDER BY it.id)) * 100) AS id,
    'ITEM' AS owner_type,
    it.id AS owner_id,
    it.code AS owner_code,
    CONCAT(it.name, ' 战斗补给效果') AS name,
    'BATTLE_SUPPLY' AS effect_scope,
    'APPLY_ALL' AS effect_mode,
    0 AS priority,
    1 AS enabled
FROM item_template it
WHERE it.enabled = 1
  AND it.effect_json IS NOT NULL
  AND JSON_VALID(it.effect_json)
  AND JSON_EXTRACT(it.effect_json, '$.battleSupply') IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM effect_rule er
      WHERE er.owner_type = 'ITEM'
        AND er.owner_code COLLATE utf8mb4_unicode_ci = it.code
        AND er.effect_scope = 'BATTLE_SUPPLY'
        AND er.enabled = 1
  );

INSERT IGNORE INTO effect_rule_item (id, effect_rule_id, effect_type, value_type, target_code, priority, enabled)
SELECT
    FLOOR(7500000000000000000 + (ROW_NUMBER() OVER (ORDER BY er.id)) * 100) AS id,
    er.id AS effect_rule_id,
    'BATTLE_SUPPLY' AS effect_type,
    'CODE' AS value_type,
    JSON_UNQUOTE(JSON_EXTRACT(it.effect_json, '$.battleSupply')) AS target_code,
    101 AS priority,
    1 AS enabled
FROM effect_rule er
JOIN item_template it ON it.code COLLATE utf8mb4_unicode_ci = er.owner_code
WHERE er.owner_type = 'ITEM'
  AND er.effect_scope = 'BATTLE_SUPPLY'
  AND er.enabled = 1
  AND NOT EXISTS (
      SELECT 1 FROM effect_rule_item eri
      WHERE eri.effect_rule_id = er.id
        AND eri.effect_type = 'BATTLE_SUPPLY'
  );

-- 2) 防御性补漏：effect_json 非空非 {} 且无任何规则的物品（理论上不存在，保险起见）
--    按 V72 同构 SQL 重跑（仅 NOT EXISTS 分支）

-- 2a) EQUIPMENT 槽位与属性
INSERT IGNORE INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled)
SELECT
    FLOOR(7400000000000000000 + 5000000 + (ROW_NUMBER() OVER (ORDER BY it.id)) * 100) AS id,
    'ITEM' AS owner_type,
    it.id AS owner_id,
    it.code AS owner_code,
    CONCAT(it.name, ' 装备效果') AS name,
    'EQUIPMENT' AS effect_scope,
    'APPLY_ALL' AS effect_mode,
    0 AS priority,
    1 AS enabled
FROM item_template it
WHERE it.enabled = 1
  AND it.item_type = 'EQUIPMENT'
  AND it.effect_json IS NOT NULL
  AND JSON_VALID(it.effect_json)
  AND (
      JSON_EXTRACT(it.effect_json, '$.slot') IS NOT NULL
      OR JSON_EXTRACT(it.effect_json, '$.hp') IS NOT NULL
      OR JSON_EXTRACT(it.effect_json, '$.mp') IS NOT NULL
      OR JSON_EXTRACT(it.effect_json, '$.attack') IS NOT NULL
      OR JSON_EXTRACT(it.effect_json, '$.defense') IS NOT NULL
  )
  AND NOT EXISTS (
      SELECT 1 FROM effect_rule er
      WHERE er.owner_type = 'ITEM'
        AND er.owner_code COLLATE utf8mb4_unicode_ci = it.code
        AND er.effect_scope = 'EQUIPMENT'
        AND er.enabled = 1
  );

INSERT IGNORE INTO effect_rule_item (id, effect_rule_id, effect_type, value_type, target_type, target_code, priority, enabled)
SELECT
    FLOOR(7500000000000000000 + 5000000 + (ROW_NUMBER() OVER (ORDER BY er.id)) * 100) AS id,
    er.id AS effect_rule_id,
    'EQUIPMENT_SLOT' AS effect_type,
    'NONE' AS value_type,
    'EQUIPMENT_SLOT' AS target_type,
    UPPER(JSON_UNQUOTE(JSON_EXTRACT(it.effect_json, '$.slot'))) AS target_code,
    10 AS priority,
    1 AS enabled
FROM effect_rule er
JOIN item_template it ON it.code COLLATE utf8mb4_unicode_ci = er.owner_code
WHERE er.owner_type = 'ITEM'
  AND er.effect_scope = 'EQUIPMENT'
  AND er.enabled = 1
  AND JSON_EXTRACT(it.effect_json, '$.slot') IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM effect_rule_item eri
      WHERE eri.effect_rule_id = er.id AND eri.effect_type = 'EQUIPMENT_SLOT'
  );

INSERT IGNORE INTO effect_rule_item (id, effect_rule_id, effect_type, stat_key, value_type, value_amount, priority, enabled)
SELECT
    FLOOR(7500000000000000000 + 5100000 + (ROW_NUMBER() OVER (ORDER BY er.id, stat_key)) * 100) AS id,
    er.id AS effect_rule_id,
    'STAT_BONUS' AS effect_type,
    stat_key,
    'FLAT' AS value_type,
    stat_value,
    CASE stat_key
        WHEN 'HP' THEN 20
        WHEN 'MP' THEN 30
        WHEN 'ATTACK' THEN 40
        WHEN 'DEFENSE' THEN 50
    END AS priority,
    1 AS enabled
FROM effect_rule er
JOIN item_template it ON it.code COLLATE utf8mb4_unicode_ci = er.owner_code
CROSS JOIN (
    SELECT 'HP' AS stat_key, CAST(JSON_EXTRACT(it2.effect_json, '$.hp') AS UNSIGNED) AS stat_value, it2.code AS item_code
    FROM item_template it2
    WHERE JSON_EXTRACT(it2.effect_json, '$.hp') IS NOT NULL AND CAST(JSON_EXTRACT(it2.effect_json, '$.hp') AS UNSIGNED) > 0
    UNION ALL
    SELECT 'MP', CAST(JSON_EXTRACT(it2.effect_json, '$.mp') AS UNSIGNED), it2.code
    FROM item_template it2
    WHERE JSON_EXTRACT(it2.effect_json, '$.mp') IS NOT NULL AND CAST(JSON_EXTRACT(it2.effect_json, '$.mp') AS UNSIGNED) > 0
    UNION ALL
    SELECT 'ATTACK', CAST(JSON_EXTRACT(it2.effect_json, '$.attack') AS UNSIGNED), it2.code
    FROM item_template it2
    WHERE JSON_EXTRACT(it2.effect_json, '$.attack') IS NOT NULL AND CAST(JSON_EXTRACT(it2.effect_json, '$.attack') AS UNSIGNED) > 0
    UNION ALL
    SELECT 'DEFENSE', CAST(JSON_EXTRACT(it2.effect_json, '$.defense') AS UNSIGNED), it2.code
    FROM item_template it2
    WHERE JSON_EXTRACT(it2.effect_json, '$.defense') IS NOT NULL AND CAST(JSON_EXTRACT(it2.effect_json, '$.defense') AS UNSIGNED) > 0
) stats
WHERE er.owner_type = 'ITEM'
  AND er.effect_scope = 'EQUIPMENT'
  AND er.enabled = 1
  AND stats.item_code COLLATE utf8mb4_unicode_ci = it.code
  AND NOT EXISTS (
      SELECT 1 FROM effect_rule_item eri
      WHERE eri.effect_rule_id = er.id
        AND eri.effect_type = 'STAT_BONUS'
        AND eri.stat_key COLLATE utf8mb4_unicode_ci = stats.stat_key
  );

-- 2b) USABLE_ITEM / SKILL_MANUAL 的 $.effects[] 数组
INSERT IGNORE INTO effect_rule (id, owner_type, owner_id, owner_code, name, effect_scope, effect_mode, priority, enabled)
SELECT
    FLOOR(7400000000000000000 + 6000000 + (ROW_NUMBER() OVER (ORDER BY it.id)) * 100) AS id,
    'ITEM' AS owner_type,
    it.id AS owner_id,
    it.code AS owner_code,
    CONCAT(it.name, ' 使用效果') AS name,
    CASE
        WHEN it.item_type = 'SKILL_MANUAL' THEN 'SKILL_MANUAL'
        ELSE 'USABLE_ITEM'
    END AS effect_scope,
    'APPLY_ALL' AS effect_mode,
    0 AS priority,
    1 AS enabled
FROM item_template it
WHERE it.enabled = 1
  AND it.effect_json IS NOT NULL
  AND JSON_VALID(it.effect_json)
  AND JSON_TYPE(JSON_EXTRACT(it.effect_json, '$.effects')) = 'ARRAY'
  AND JSON_LENGTH(JSON_EXTRACT(it.effect_json, '$.effects')) > 0
  AND NOT EXISTS (
      SELECT 1 FROM effect_rule er
      WHERE er.owner_type = 'ITEM'
        AND er.owner_code COLLATE utf8mb4_unicode_ci = it.code
        AND er.effect_scope IN ('USABLE_ITEM', 'SKILL_MANUAL')
        AND er.enabled = 1
  );

INSERT IGNORE INTO effect_rule_item (id, effect_rule_id, effect_type, value_type, value_amount, percent_value, priority, enabled)
SELECT
    FLOOR(7500000000000000000 + 6000000 + (ROW_NUMBER() OVER (ORDER BY er.id, effect_data.ordinality)) * 100) AS id,
    er.id AS effect_rule_id,
    effect_data.effect_type,
    CASE
        WHEN effect_data.effect_type IN ('HEAL_HP', 'RESTORE_MP') THEN 'PERCENT'
        WHEN effect_data.effect_type IN ('ADD_EXP', 'REDUCE_PILL_TOXIN') THEN 'FLAT'
        ELSE 'NONE'
    END AS value_type,
    CASE
        WHEN effect_data.effect_type IN ('ADD_EXP', 'REDUCE_PILL_TOXIN') THEN effect_data.value
        ELSE NULL
    END AS value_amount,
    CASE
        WHEN effect_data.effect_type IN ('HEAL_HP', 'RESTORE_MP') THEN effect_data.value
        ELSE NULL
    END AS percent_value,
    100 + effect_data.ordinality AS priority,
    1 AS enabled
FROM effect_rule er
JOIN item_template it ON it.code COLLATE utf8mb4_unicode_ci = er.owner_code
CROSS JOIN JSON_TABLE(
    it.effect_json,
    '$.effects[*]' COLUMNS(
        ordinality FOR ORDINALITY,
        effect_type VARCHAR(50) PATH '$.type',
        value INT PATH '$.value'
    )
) AS effect_data
WHERE er.owner_type = 'ITEM'
  AND er.effect_scope IN ('USABLE_ITEM', 'SKILL_MANUAL')
  AND er.enabled = 1
  AND effect_data.effect_type IN ('HEAL_HP', 'RESTORE_MP', 'ADD_EXP', 'CLEAR_PILL_TOXIN', 'REDUCE_PILL_TOXIN', 'UNLOCK_SKILL')
  AND NOT EXISTS (
      SELECT 1 FROM effect_rule_item eri
      WHERE eri.effect_rule_id = er.id
        AND eri.effect_type COLLATE utf8mb4_unicode_ci = effect_data.effect_type
        AND eri.priority = 100 + effect_data.ordinality
  );

-- 3) 删列：item_template.effect_json
ALTER TABLE item_template DROP COLUMN effect_json;
