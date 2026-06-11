-- 阶段 4.7-E：秘境旧 JSON 到 reward_rule/cost_rule 覆盖率校验
--
-- 目的：
-- 1. 校验 secret_realm_template.drop_table_json 中 step.reward 是否被 SECRET_REALM_STEP reward_rule 覆盖。
-- 2. 校验 secret_realm_template.first_clear_reward_json 是否被 SECRET_REALM_FIRST_CLEAR reward_rule 覆盖。
-- 3. 校验 secret_realm_template.entry_cost_json 是否被 SECRET_REALM_ENTRY cost_rule 覆盖。
-- 4. 找出新规则中 ITEM target_id 为空或关联不到 enabled item_template 的记录。
-- 5. 输出秘境新链路开关状态。
-- 6. 输出 drop_table_json 中仍未结构化的步骤结构统计。
--
-- 说明：
-- - 本 SQL 只用于校验，不修改数据。
-- - MySQL 8 可执行。
-- - 4.7-E 不删除旧 JSON；缺失项需要先作为数据清理任务记录。
-- - drop_table_json 的 step/title/type/npcTemplateId 仍未迁移，删除字段前需要 secret_realm_step 等结构化模型。

SELECT '1. enabled secret_realm_template total' AS check_name;

SELECT COUNT(*) AS enabled_secret_realms
FROM secret_realm_template realm
WHERE realm.enabled = 1;

SELECT '2. legacy drop_table_json step structure still stored in JSON' AS check_name;

SELECT
    step_spec.step_type,
    COUNT(*) AS step_rows
FROM secret_realm_template realm
JOIN JSON_TABLE(
    COALESCE(realm.drop_table_json, JSON_ARRAY()),
    '$[*]'
    COLUMNS (
        step_no INT PATH '$.step',
        step_type VARCHAR(32) PATH '$.type' NULL ON EMPTY
    )
) step_spec
WHERE realm.enabled = 1
  AND step_spec.step_no IS NOT NULL
GROUP BY step_spec.step_type
ORDER BY step_spec.step_type;

SELECT '3. SECRET_REALM_STEP reward_rule counts' AS check_name;

SELECT
    COUNT(*) AS reward_rules,
    SUM(rule.enabled = 1) AS enabled_reward_rules
FROM reward_rule rule
WHERE rule.owner_type = 'SECRET_REALM_STEP';

SELECT
    COUNT(*) AS reward_rule_items,
    SUM(rule.enabled = 1 AND item.enabled = 1) AS enabled_reward_rule_items
FROM reward_rule rule
JOIN reward_rule_item item ON item.reward_rule_id = rule.id
WHERE rule.owner_type = 'SECRET_REALM_STEP';

SELECT '4. legacy step reward objects not covered by enabled SECRET_REALM_STEP reward_rule' AS check_name;

WITH legacy_steps AS (
    SELECT
        realm.id AS realm_id,
        realm.code AS realm_code,
        realm.name AS realm_name,
        step_spec.step_no,
        CONCAT(realm.code, ':', step_spec.step_no) AS owner_code
    FROM secret_realm_template realm
    JOIN JSON_TABLE(
        COALESCE(realm.drop_table_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            step_no INT PATH '$.step',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) step_spec
    WHERE realm.enabled = 1
      AND step_spec.step_no IS NOT NULL
      AND JSON_TYPE(step_spec.reward_json) = 'OBJECT'
)
SELECT legacy.realm_id, legacy.realm_code, legacy.realm_name, legacy.step_no, legacy.owner_code
FROM legacy_steps legacy
WHERE NOT EXISTS (
    SELECT 1
    FROM reward_rule rule
    WHERE rule.owner_type = 'SECRET_REALM_STEP'
      AND rule.owner_code = legacy.owner_code
      AND rule.enabled = 1
)
ORDER BY legacy.realm_id, legacy.step_no;

SELECT '5. legacy step reward targets not covered by enabled reward_rule_item' AS check_name;

WITH legacy_step_targets AS (
    SELECT
        realm.id AS realm_id,
        realm.code AS realm_code,
        step_spec.step_no,
        CONCAT(realm.code, ':', step_spec.step_no) AS owner_code,
        'STAT' AS target_type,
        'EXP' AS target_code,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(step_spec.reward_json, '$.exp')) AS UNSIGNED) AS quantity
    FROM secret_realm_template realm
    JOIN JSON_TABLE(
        COALESCE(realm.drop_table_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            step_no INT PATH '$.step',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) step_spec
    WHERE realm.enabled = 1
      AND step_spec.step_no IS NOT NULL
      AND JSON_TYPE(step_spec.reward_json) = 'OBJECT'
      AND JSON_EXTRACT(step_spec.reward_json, '$.exp') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(step_spec.reward_json, '$.exp')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        realm.id AS realm_id,
        realm.code AS realm_code,
        step_spec.step_no,
        CONCAT(realm.code, ':', step_spec.step_no) AS owner_code,
        'CURRENCY' AS target_type,
        'SPIRIT_STONE' AS target_code,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(step_spec.reward_json, '$.spiritStone')) AS UNSIGNED) AS quantity
    FROM secret_realm_template realm
    JOIN JSON_TABLE(
        COALESCE(realm.drop_table_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            step_no INT PATH '$.step',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) step_spec
    WHERE realm.enabled = 1
      AND step_spec.step_no IS NOT NULL
      AND JSON_TYPE(step_spec.reward_json) = 'OBJECT'
      AND JSON_EXTRACT(step_spec.reward_json, '$.spiritStone') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(step_spec.reward_json, '$.spiritStone')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        realm.id AS realm_id,
        realm.code AS realm_code,
        step_spec.step_no,
        CONCAT(realm.code, ':', step_spec.step_no) AS owner_code,
        'ITEM' AS target_type,
        UPPER(TRIM(CONVERT(parsed.raw_code USING utf8mb4))) COLLATE utf8mb4_unicode_ci AS target_code,
        GREATEST(1, COALESCE(parsed.quantity, 1)) AS quantity
    FROM secret_realm_template realm
    JOIN JSON_TABLE(
        COALESCE(realm.drop_table_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            step_no INT PATH '$.step',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) step_spec
    JOIN JSON_TABLE(
        COALESCE(step_spec.reward_json, JSON_OBJECT()),
        '$.items[*]'
        COLUMNS (
            raw_code VARCHAR(128) PATH '$.code',
            quantity INT PATH '$.quantity' NULL ON EMPTY
        )
    ) parsed
    WHERE realm.enabled = 1
      AND step_spec.step_no IS NOT NULL
      AND JSON_TYPE(step_spec.reward_json) = 'OBJECT'
      AND parsed.raw_code IS NOT NULL
      AND TRIM(parsed.raw_code) <> ''
)
SELECT
    legacy.realm_id,
    legacy.realm_code,
    legacy.step_no,
    legacy.owner_code,
    legacy.target_type,
    legacy.target_code,
    legacy.quantity
FROM legacy_step_targets legacy
WHERE NOT EXISTS (
    SELECT 1
    FROM reward_rule rule
    JOIN reward_rule_item item ON item.reward_rule_id = rule.id
    WHERE rule.owner_type = 'SECRET_REALM_STEP'
      AND rule.owner_code = legacy.owner_code
      AND rule.enabled = 1
      AND item.enabled = 1
      AND item.target_type = legacy.target_type
      AND item.target_code = legacy.target_code
      AND item.quantity_min = legacy.quantity
      AND item.quantity_max = legacy.quantity
)
ORDER BY legacy.realm_id, legacy.step_no, legacy.target_type, legacy.target_code;

SELECT '6. SECRET_REALM_FIRST_CLEAR reward_rule counts' AS check_name;

SELECT
    COUNT(*) AS reward_rules,
    SUM(rule.enabled = 1) AS enabled_reward_rules
FROM reward_rule rule
WHERE rule.owner_type = 'SECRET_REALM_FIRST_CLEAR';

SELECT
    COUNT(*) AS reward_rule_items,
    SUM(rule.enabled = 1 AND item.enabled = 1) AS enabled_reward_rule_items
FROM reward_rule rule
JOIN reward_rule_item item ON item.reward_rule_id = rule.id
WHERE rule.owner_type = 'SECRET_REALM_FIRST_CLEAR';

SELECT '7. legacy first_clear_reward_json not covered by enabled SECRET_REALM_FIRST_CLEAR reward_rule' AS check_name;

SELECT realm.id, realm.code, realm.name
FROM secret_realm_template realm
WHERE realm.enabled = 1
  AND JSON_TYPE(CAST(realm.first_clear_reward_json AS JSON)) = 'OBJECT'
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      WHERE rule.owner_type = 'SECRET_REALM_FIRST_CLEAR'
        AND rule.owner_code = realm.code
        AND rule.enabled = 1
  )
ORDER BY realm.id;

SELECT '8. legacy first clear reward targets not covered by enabled reward_rule_item' AS check_name;

WITH legacy_first_clear_targets AS (
    SELECT
        realm.id AS realm_id,
        realm.code AS realm_code,
        'STAT' AS target_type,
        'EXP' AS target_code,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.first_clear_reward_json, '$.exp')) AS UNSIGNED) AS quantity
    FROM secret_realm_template realm
    WHERE realm.enabled = 1
      AND JSON_TYPE(CAST(realm.first_clear_reward_json AS JSON)) = 'OBJECT'
      AND JSON_EXTRACT(realm.first_clear_reward_json, '$.exp') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.first_clear_reward_json, '$.exp')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        realm.id AS realm_id,
        realm.code AS realm_code,
        'CURRENCY' AS target_type,
        'SPIRIT_STONE' AS target_code,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.first_clear_reward_json, '$.spiritStone')) AS UNSIGNED) AS quantity
    FROM secret_realm_template realm
    WHERE realm.enabled = 1
      AND JSON_TYPE(CAST(realm.first_clear_reward_json AS JSON)) = 'OBJECT'
      AND JSON_EXTRACT(realm.first_clear_reward_json, '$.spiritStone') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.first_clear_reward_json, '$.spiritStone')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        realm.id AS realm_id,
        realm.code AS realm_code,
        'ITEM' AS target_type,
        UPPER(TRIM(CONVERT(parsed.raw_code USING utf8mb4))) COLLATE utf8mb4_unicode_ci AS target_code,
        GREATEST(1, COALESCE(parsed.quantity, 1)) AS quantity
    FROM secret_realm_template realm
    JOIN JSON_TABLE(
        COALESCE(CAST(realm.first_clear_reward_json AS JSON), JSON_OBJECT()),
        '$.items[*]'
        COLUMNS (
            raw_code VARCHAR(128) PATH '$.code',
            quantity INT PATH '$.quantity' NULL ON EMPTY
        )
    ) parsed
    WHERE realm.enabled = 1
      AND JSON_TYPE(CAST(realm.first_clear_reward_json AS JSON)) = 'OBJECT'
      AND parsed.raw_code IS NOT NULL
      AND TRIM(parsed.raw_code) <> ''
)
SELECT
    legacy.realm_id,
    legacy.realm_code,
    legacy.target_type,
    legacy.target_code,
    legacy.quantity
FROM legacy_first_clear_targets legacy
WHERE NOT EXISTS (
    SELECT 1
    FROM reward_rule rule
    JOIN reward_rule_item item ON item.reward_rule_id = rule.id
    WHERE rule.owner_type = 'SECRET_REALM_FIRST_CLEAR'
      AND rule.owner_code = legacy.realm_code
      AND rule.enabled = 1
      AND item.enabled = 1
      AND item.target_type = legacy.target_type
      AND item.target_code = legacy.target_code
      AND item.quantity_min = legacy.quantity
      AND item.quantity_max = legacy.quantity
)
ORDER BY legacy.realm_id, legacy.target_type, legacy.target_code;

SELECT '9. SECRET_REALM_ENTRY cost_rule counts' AS check_name;

SELECT
    COUNT(*) AS cost_rules,
    SUM(rule.enabled = 1) AS enabled_cost_rules
FROM cost_rule rule
WHERE rule.owner_type = 'SECRET_REALM_ENTRY';

SELECT
    COUNT(*) AS cost_rule_items,
    SUM(rule.enabled = 1 AND item.enabled = 1) AS enabled_cost_rule_items
FROM cost_rule rule
JOIN cost_rule_item item ON item.cost_rule_id = rule.id
WHERE rule.owner_type = 'SECRET_REALM_ENTRY';

SELECT '10. legacy entry_cost_json spiritStone not covered by enabled SECRET_REALM_ENTRY cost_rule_item' AS check_name;

SELECT
    realm.id AS realm_id,
    realm.code AS realm_code,
    CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone')) AS UNSIGNED) AS spirit_stone_cost
FROM secret_realm_template realm
WHERE realm.enabled = 1
  AND JSON_TYPE(CAST(realm.entry_cost_json AS JSON)) = 'OBJECT'
  AND JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone') IS NOT NULL
  AND CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone')) AS UNSIGNED) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM cost_rule rule
      JOIN cost_rule_item item ON item.cost_rule_id = rule.id
      WHERE rule.owner_type = 'SECRET_REALM_ENTRY'
        AND rule.owner_code = realm.code
        AND rule.enabled = 1
        AND item.enabled = 1
        AND item.target_type = 'CURRENCY'
        AND item.target_code = 'SPIRIT_STONE'
        AND item.quantity = CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone')) AS UNSIGNED)
  )
ORDER BY realm.id;

SELECT '11. enabled secret realm reward_rule ITEM rows with null target_id or disabled/missing item_template' AS check_name;

SELECT
    rule.owner_type,
    rule.owner_id,
    rule.owner_code,
    item.id AS reward_rule_item_id,
    item.target_id,
    item.target_code,
    template.enabled AS item_enabled
FROM reward_rule rule
JOIN reward_rule_item item ON item.reward_rule_id = rule.id
LEFT JOIN item_template template ON template.id = item.target_id
WHERE rule.owner_type IN ('SECRET_REALM_STEP', 'SECRET_REALM_FIRST_CLEAR')
  AND rule.enabled = 1
  AND item.enabled = 1
  AND item.target_type = 'ITEM'
  AND (
      item.target_id IS NULL
      OR template.id IS NULL
      OR template.enabled <> 1
  )
ORDER BY rule.owner_type, rule.owner_code, item.target_code;

SELECT '12. secret realm migration switches' AS check_name;

SELECT config_key, config_value, enabled
FROM game_config
WHERE config_key IN (
    'reward.secret-realm-step.enabled',
    'reward.secret-realm-first-clear.enabled',
    'cost.secret-realm-entry.enabled'
)
ORDER BY config_key;
