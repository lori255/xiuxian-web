-- 阶段 4.7-I：长期任务旧 reward_json 到 reward_rule/reward_rule_item 覆盖率校验
--
-- 目的：
-- 1. 统计 enabled long_task_template 和 reward_json key 分布。
-- 2. 校验 long_task_template.reward_json 中 exp/spiritStone/items 是否被 LONG_TASK reward_rule_item 覆盖。
-- 3. 找出 LONG_TASK reward_rule_item 中未匹配 item_template 或异常目标。
-- 4. 输出 reward.long-task.enabled 当前值。
--
-- 说明：
-- - 本 SQL 只用于校验，不修改数据。
-- - MySQL 8 可执行。
-- - 4.7-I 不删除 reward_json；缺失项需要先作为数据清理任务记录。

SELECT '1. enabled long_task_template total' AS check_name;

SELECT COUNT(*) AS enabled_long_tasks
FROM long_task_template task
WHERE task.enabled = 1;

SELECT '2. enabled long_task_template reward_json key distribution' AS check_name;

SELECT
    keys_view.reward_key,
    COUNT(*) AS rows_count
FROM long_task_template task
JOIN JSON_TABLE(
    JSON_KEYS(task.reward_json),
    '$[*]'
    COLUMNS (
        reward_key VARCHAR(64) PATH '$'
    )
) keys_view
WHERE task.enabled = 1
GROUP BY keys_view.reward_key
ORDER BY keys_view.reward_key;

SELECT '3. LONG_TASK reward_rule counts' AS check_name;

SELECT
    COUNT(*) AS reward_rules,
    SUM(rule.enabled = 1) AS enabled_reward_rules
FROM reward_rule rule
WHERE rule.owner_type = 'LONG_TASK';

SELECT
    COUNT(*) AS reward_rule_items,
    SUM(rule.enabled = 1 AND item.enabled = 1) AS enabled_reward_rule_items
FROM reward_rule rule
JOIN reward_rule_item item ON item.reward_rule_id = rule.id
WHERE rule.owner_type = 'LONG_TASK';

SELECT '4. legacy long_task reward_json exp not covered by enabled LONG_TASK reward_rule_item' AS check_name;

SELECT
    task.id AS task_id,
    task.code AS task_code,
    task.name AS task_name,
    CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.exp')) AS UNSIGNED) AS exp_reward
FROM long_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND JSON_EXTRACT(task.reward_json, '$.exp') IS NOT NULL
  AND CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.exp')) AS UNSIGNED) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      JOIN reward_rule_item item ON item.reward_rule_id = rule.id
      WHERE rule.owner_type = 'LONG_TASK'
        AND rule.owner_code = task.code
        AND rule.enabled = 1
        AND item.enabled = 1
        AND item.target_type = 'STAT'
        AND item.target_code = 'EXP'
        AND item.quantity_min = CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.exp')) AS UNSIGNED)
        AND item.quantity_max = CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.exp')) AS UNSIGNED)
  )
ORDER BY task.id;

SELECT '5. legacy long_task reward_json spiritStone not covered by enabled LONG_TASK reward_rule_item' AS check_name;

SELECT
    task.id AS task_id,
    task.code AS task_code,
    task.name AS task_name,
    CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.spiritStone')) AS UNSIGNED) AS spirit_stone_reward
FROM long_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND JSON_EXTRACT(task.reward_json, '$.spiritStone') IS NOT NULL
  AND CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.spiritStone')) AS UNSIGNED) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      JOIN reward_rule_item item ON item.reward_rule_id = rule.id
      WHERE rule.owner_type = 'LONG_TASK'
        AND rule.owner_code = task.code
        AND rule.enabled = 1
        AND item.enabled = 1
        AND item.target_type = 'CURRENCY'
        AND item.target_code = 'SPIRIT_STONE'
        AND item.quantity_min = CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.spiritStone')) AS UNSIGNED)
        AND item.quantity_max = CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.spiritStone')) AS UNSIGNED)
  )
ORDER BY task.id;

SELECT '6. legacy long_task reward_json items not covered by enabled LONG_TASK reward_rule_item' AS check_name;

SELECT
    task.id AS task_id,
    task.code AS task_code,
    task.name AS task_name,
    UPPER(CONVERT(parsed.raw_code USING utf8mb4)) AS item_code,
    GREATEST(1, COALESCE(parsed.quantity, 1)) AS quantity
FROM long_task_template task
JOIN JSON_TABLE(
    COALESCE(task.reward_json, JSON_OBJECT()),
    '$.items[*]'
    COLUMNS (
        ordinality FOR ORDINALITY,
        raw_code VARCHAR(128) PATH '$.code',
        quantity INT PATH '$.quantity' NULL ON EMPTY
    )
) parsed
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND parsed.raw_code IS NOT NULL
  AND TRIM(parsed.raw_code) <> ''
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      JOIN reward_rule_item item ON item.reward_rule_id = rule.id
      WHERE rule.owner_type = 'LONG_TASK'
        AND rule.owner_code = task.code
        AND rule.enabled = 1
        AND item.enabled = 1
        AND item.target_type = 'ITEM'
        AND item.target_code = UPPER(CONVERT(parsed.raw_code USING utf8mb4)) COLLATE utf8mb4_unicode_ci
        AND item.quantity_min = GREATEST(1, COALESCE(parsed.quantity, 1))
        AND item.quantity_max = GREATEST(1, COALESCE(parsed.quantity, 1))
  )
ORDER BY task.id, parsed.ordinality;

SELECT '7. enabled LONG_TASK ITEM reward_rule_item rows with unresolved item_template' AS check_name;

SELECT
    rule.id AS reward_rule_id,
    rule.owner_code,
    item.id AS reward_rule_item_id,
    item.target_id,
    item.target_code
FROM reward_rule rule
JOIN reward_rule_item item ON item.reward_rule_id = rule.id
LEFT JOIN item_template template
  ON template.id = item.target_id
 AND template.code = item.target_code
 AND template.enabled = 1
WHERE rule.owner_type = 'LONG_TASK'
  AND rule.enabled = 1
  AND item.enabled = 1
  AND item.target_type = 'ITEM'
  AND template.id IS NULL
ORDER BY rule.owner_code, item.id;

SELECT '8. enabled LONG_TASK reward_rule_item rows with unsupported target' AS check_name;

SELECT
    rule.id AS reward_rule_id,
    rule.owner_code,
    item.id AS reward_rule_item_id,
    item.target_type,
    item.target_code,
    item.quantity_min,
    item.quantity_max
FROM reward_rule rule
JOIN reward_rule_item item ON item.reward_rule_id = rule.id
WHERE rule.owner_type = 'LONG_TASK'
  AND rule.enabled = 1
  AND item.enabled = 1
  AND NOT (
      (item.target_type = 'STAT' AND item.target_code = 'EXP' AND item.quantity_min > 0 AND item.quantity_max > 0)
      OR (item.target_type = 'CURRENCY' AND item.target_code = 'SPIRIT_STONE' AND item.quantity_min > 0 AND item.quantity_max > 0)
      OR (item.target_type = 'ITEM' AND item.target_code IS NOT NULL AND item.target_code <> '' AND item.quantity_min > 0 AND item.quantity_max > 0)
  )
ORDER BY rule.owner_code, item.id;

SELECT '9. long task reward switch' AS check_name;

SELECT config_key, config_value, enabled
FROM game_config
WHERE config_key = 'reward.long-task.enabled';
