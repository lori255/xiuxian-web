-- 阶段 4.6：物品效果规则化第一轮
--
-- 只迁移 item_template.effect_json 到 effect_rule / effect_rule_item。
-- 本阶段只切换物品详情 / 图鉴效果展示的权威数据源。
-- 不删除 item_template.effect_json，不修改 InventoryService.useItem() 或装备执行逻辑。

CREATE TABLE effect_rule (
    id BIGINT PRIMARY KEY,
    owner_type VARCHAR(32) NOT NULL,
    owner_id BIGINT NULL,
    owner_code VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    effect_scope VARCHAR(32) NOT NULL,
    effect_mode VARCHAR(32) NOT NULL DEFAULT 'APPLY_ALL',
    condition_rule_group_id BIGINT NULL,
    priority INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_effect_rule_owner_scope (owner_type, owner_code, effect_scope),
    KEY idx_effect_rule_owner_enabled (owner_type, owner_code, enabled, priority),
    KEY idx_effect_rule_scope_enabled (effect_scope, enabled, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE effect_rule_item (
    id BIGINT PRIMARY KEY,
    effect_rule_id BIGINT NOT NULL,
    effect_type VARCHAR(64) NOT NULL,
    stat_key VARCHAR(64) NULL,
    value_type VARCHAR(32) NULL,
    value_amount INT NULL,
    percent_value INT NULL,
    duration_rounds INT NULL,
    target_type VARCHAR(32) NULL,
    target_code VARCHAR(128) NULL,
    condition_rule_group_id BIGINT NULL,
    priority INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_effect_rule_item_rule (effect_rule_id, enabled, priority),
    KEY idx_effect_rule_item_type (effect_type, enabled),
    CONSTRAINT fk_effect_rule_item_rule FOREIGN KEY (effect_rule_id) REFERENCES effect_rule(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO effect_rule (
    id,
    owner_type,
    owner_id,
    owner_code,
    name,
    effect_scope,
    effect_mode,
    priority,
    enabled
)
SELECT
    7400000000000000000 + ROW_NUMBER() OVER (ORDER BY item.id, item.code) AS id,
    'ITEM' AS owner_type,
    item.id AS owner_id,
    item.code AS owner_code,
    CONCAT(item.name, '效果') AS name,
    CASE
        WHEN item.item_type = 'EQUIPMENT' THEN 'EQUIPMENT'
        WHEN item.item_type = 'SKILL_MANUAL' THEN 'SKILL_MANUAL'
        ELSE 'USABLE_ITEM'
    END AS effect_scope,
    'APPLY_ALL' AS effect_mode,
    item.id AS priority,
    1 AS enabled
FROM item_template item
WHERE item.enabled = 1
  AND (
      JSON_CONTAINS_PATH(item.effect_json, 'one', '$.effects[0].type')
      OR JSON_CONTAINS_PATH(item.effect_json, 'one', '$.slot')
      OR JSON_EXTRACT(item.effect_json, '$.hp') IS NOT NULL
      OR JSON_EXTRACT(item.effect_json, '$.mp') IS NOT NULL
      OR JSON_EXTRACT(item.effect_json, '$.attack') IS NOT NULL
      OR JSON_EXTRACT(item.effect_json, '$.defense') IS NOT NULL
  )
  AND NOT EXISTS (
      SELECT 1
      FROM effect_rule existing
      WHERE existing.owner_type = 'ITEM'
        AND existing.owner_code = item.code
        AND existing.effect_scope = CASE
            WHEN item.item_type = 'EQUIPMENT' THEN 'EQUIPMENT'
            WHEN item.item_type = 'SKILL_MANUAL' THEN 'SKILL_MANUAL'
            ELSE 'USABLE_ITEM'
        END
  );

INSERT INTO effect_rule_item (
    id,
    effect_rule_id,
    effect_type,
    stat_key,
    value_type,
    value_amount,
    percent_value,
    duration_rounds,
    target_type,
    target_code,
    priority,
    enabled
)
SELECT
    7410000000000000000 + ROW_NUMBER() OVER (
        ORDER BY source.effect_rule_id, source.priority, source.effect_type, source.stat_key, source.target_code
    ) AS id,
    source.effect_rule_id,
    source.effect_type,
    source.stat_key,
    source.value_type,
    source.value_amount,
    source.percent_value,
    NULL AS duration_rounds,
    source.target_type,
    source.target_code,
    source.priority,
    1 AS enabled
FROM (
    SELECT
        rule.id AS effect_rule_id,
        UPPER(parsed.effect_type) COLLATE utf8mb4_unicode_ci AS effect_type,
        NULL AS stat_key,
        CASE UPPER(parsed.effect_type)
            WHEN 'HEAL_HP' THEN 'PERCENT'
            WHEN 'RESTORE_MP' THEN 'PERCENT'
            WHEN 'ADD_EXP' THEN 'FLAT'
            WHEN 'CLEAR_PILL_TOXIN' THEN 'NONE'
            WHEN 'REDUCE_PILL_TOXIN' THEN 'FLAT'
            WHEN 'UNLOCK_SKILL' THEN 'NONE'
            ELSE NULL
        END AS value_type,
        CASE UPPER(parsed.effect_type)
            WHEN 'ADD_EXP' THEN parsed.value_amount
            WHEN 'REDUCE_PILL_TOXIN' THEN parsed.value_amount
            ELSE NULL
        END AS value_amount,
        CASE UPPER(parsed.effect_type)
            WHEN 'HEAL_HP' THEN parsed.value_amount
            WHEN 'RESTORE_MP' THEN parsed.value_amount
            ELSE NULL
        END AS percent_value,
        NULL AS target_type,
        NULL AS target_code,
        100 + parsed.ordinality AS priority
    FROM item_template item
    JOIN effect_rule rule
      ON rule.owner_type = 'ITEM'
     AND rule.owner_code = item.code
    JOIN JSON_TABLE(
        COALESCE(item.effect_json, JSON_OBJECT()),
        '$.effects[*]'
        COLUMNS (
            ordinality FOR ORDINALITY,
            effect_type VARCHAR(64) PATH '$.type',
            value_amount INT PATH '$.value' NULL ON EMPTY
        )
    ) parsed
    WHERE item.enabled = 1
      AND parsed.effect_type IS NOT NULL
      AND UPPER(parsed.effect_type) IN (
          'HEAL_HP',
          'RESTORE_MP',
          'ADD_EXP',
          'CLEAR_PILL_TOXIN',
          'REDUCE_PILL_TOXIN',
          'UNLOCK_SKILL'
      )

    UNION ALL

    SELECT
        rule.id AS effect_rule_id,
        'EQUIPMENT_SLOT' AS effect_type,
        NULL AS stat_key,
        'CODE' AS value_type,
        NULL AS value_amount,
        NULL AS percent_value,
        'EQUIPMENT_SLOT' AS target_type,
        UPPER(JSON_UNQUOTE(JSON_EXTRACT(item.effect_json, '$.slot'))) COLLATE utf8mb4_unicode_ci AS target_code,
        10 AS priority
    FROM item_template item
    JOIN effect_rule rule
      ON rule.owner_type = 'ITEM'
     AND rule.owner_code = item.code
     AND rule.effect_scope = 'EQUIPMENT'
    WHERE item.enabled = 1
      AND item.item_type = 'EQUIPMENT'
      AND JSON_EXTRACT(item.effect_json, '$.slot') IS NOT NULL

    UNION ALL

    SELECT
        rule.id AS effect_rule_id,
        'STAT_BONUS' AS effect_type,
        'HP' AS stat_key,
        'FLAT' AS value_type,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(item.effect_json, '$.hp')) AS SIGNED) AS value_amount,
        NULL AS percent_value,
        NULL AS target_type,
        NULL AS target_code,
        20 AS priority
    FROM item_template item
    JOIN effect_rule rule
      ON rule.owner_type = 'ITEM'
     AND rule.owner_code = item.code
     AND rule.effect_scope = 'EQUIPMENT'
    WHERE item.enabled = 1
      AND item.item_type = 'EQUIPMENT'
      AND JSON_EXTRACT(item.effect_json, '$.hp') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(item.effect_json, '$.hp')) AS SIGNED) > 0

    UNION ALL

    SELECT
        rule.id AS effect_rule_id,
        'STAT_BONUS' AS effect_type,
        'MP' AS stat_key,
        'FLAT' AS value_type,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(item.effect_json, '$.mp')) AS SIGNED) AS value_amount,
        NULL AS percent_value,
        NULL AS target_type,
        NULL AS target_code,
        30 AS priority
    FROM item_template item
    JOIN effect_rule rule
      ON rule.owner_type = 'ITEM'
     AND rule.owner_code = item.code
     AND rule.effect_scope = 'EQUIPMENT'
    WHERE item.enabled = 1
      AND item.item_type = 'EQUIPMENT'
      AND JSON_EXTRACT(item.effect_json, '$.mp') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(item.effect_json, '$.mp')) AS SIGNED) > 0

    UNION ALL

    SELECT
        rule.id AS effect_rule_id,
        'STAT_BONUS' AS effect_type,
        'ATTACK' AS stat_key,
        'FLAT' AS value_type,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(item.effect_json, '$.attack')) AS SIGNED) AS value_amount,
        NULL AS percent_value,
        NULL AS target_type,
        NULL AS target_code,
        40 AS priority
    FROM item_template item
    JOIN effect_rule rule
      ON rule.owner_type = 'ITEM'
     AND rule.owner_code = item.code
     AND rule.effect_scope = 'EQUIPMENT'
    WHERE item.enabled = 1
      AND item.item_type = 'EQUIPMENT'
      AND JSON_EXTRACT(item.effect_json, '$.attack') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(item.effect_json, '$.attack')) AS SIGNED) > 0

    UNION ALL

    SELECT
        rule.id AS effect_rule_id,
        'STAT_BONUS' AS effect_type,
        'DEFENSE' AS stat_key,
        'FLAT' AS value_type,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(item.effect_json, '$.defense')) AS SIGNED) AS value_amount,
        NULL AS percent_value,
        NULL AS target_type,
        NULL AS target_code,
        50 AS priority
    FROM item_template item
    JOIN effect_rule rule
      ON rule.owner_type = 'ITEM'
     AND rule.owner_code = item.code
     AND rule.effect_scope = 'EQUIPMENT'
    WHERE item.enabled = 1
      AND item.item_type = 'EQUIPMENT'
      AND JSON_EXTRACT(item.effect_json, '$.defense') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(item.effect_json, '$.defense')) AS SIGNED) > 0
) source
WHERE source.effect_type IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM effect_rule_item existing
      WHERE existing.effect_rule_id = source.effect_rule_id
        AND existing.effect_type = source.effect_type
        AND COALESCE(existing.stat_key, '') = COALESCE(source.stat_key, '')
        AND COALESCE(existing.target_code, '') = COALESCE(source.target_code, '')
        AND COALESCE(existing.value_amount, -1) = COALESCE(source.value_amount, -1)
        AND COALESCE(existing.percent_value, -1) = COALESCE(source.percent_value, -1)
  );
