-- 阶段 4.7-H：长期任务旧 cost_json 到 cost_rule/cost_rule_item 覆盖率校验
--
-- 目的：
-- 1. 统计 enabled long_task_template 和 cost_json key 分布。
-- 2. 校验 long_task_template.cost_json.spiritStone 是否被 LONG_TASK cost_rule_item 覆盖。
-- 3. 找出 cost_rule_item 中异常的 LONG_TASK 成本记录。
-- 4. 输出 cost.long-task.enabled 当前值。
--
-- 说明：
-- - 本 SQL 只用于校验，不修改数据。
-- - MySQL 8 可执行。
-- - 4.7-H 不删除 cost_json；缺失项需要先作为数据清理任务记录。

SELECT '1. enabled long_task_template total' AS check_name;

SELECT COUNT(*) AS enabled_long_tasks
FROM long_task_template task
WHERE task.enabled = 1;

SELECT '2. enabled long_task_template cost_json key distribution' AS check_name;

SELECT
    keys_view.cost_key,
    COUNT(*) AS rows_count
FROM long_task_template task
JOIN JSON_TABLE(
    JSON_KEYS(task.cost_json),
    '$[*]'
    COLUMNS (
        cost_key VARCHAR(64) PATH '$'
    )
) keys_view
WHERE task.enabled = 1
GROUP BY keys_view.cost_key
ORDER BY keys_view.cost_key;

SELECT '3. LONG_TASK cost_rule counts' AS check_name;

SELECT
    COUNT(*) AS cost_rules,
    SUM(rule.enabled = 1) AS enabled_cost_rules
FROM cost_rule rule
WHERE rule.owner_type = 'LONG_TASK';

SELECT
    COUNT(*) AS cost_rule_items,
    SUM(rule.enabled = 1 AND item.enabled = 1) AS enabled_cost_rule_items
FROM cost_rule rule
JOIN cost_rule_item item ON item.cost_rule_id = rule.id
WHERE rule.owner_type = 'LONG_TASK';

SELECT '4. legacy long_task cost_json spiritStone not covered by enabled LONG_TASK cost_rule_item' AS check_name;

SELECT
    task.id AS task_id,
    task.code AS task_code,
    task.name AS task_name,
    CAST(JSON_UNQUOTE(JSON_EXTRACT(task.cost_json, '$.spiritStone')) AS UNSIGNED) AS spirit_stone_cost
FROM long_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.cost_json AS JSON)) = 'OBJECT'
  AND JSON_EXTRACT(task.cost_json, '$.spiritStone') IS NOT NULL
  AND CAST(JSON_UNQUOTE(JSON_EXTRACT(task.cost_json, '$.spiritStone')) AS UNSIGNED) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM cost_rule rule
      JOIN cost_rule_item item ON item.cost_rule_id = rule.id
      WHERE rule.owner_type = 'LONG_TASK'
        AND rule.owner_code = task.code
        AND rule.enabled = 1
        AND item.enabled = 1
        AND item.target_type = 'CURRENCY'
        AND item.target_code = 'SPIRIT_STONE'
        AND item.quantity = CAST(JSON_UNQUOTE(JSON_EXTRACT(task.cost_json, '$.spiritStone')) AS UNSIGNED)
  )
ORDER BY task.id;

SELECT '5. enabled LONG_TASK cost_rule_item rows with unsupported target' AS check_name;

SELECT
    rule.id AS cost_rule_id,
    rule.owner_code,
    item.id AS cost_rule_item_id,
    item.target_type,
    item.target_code,
    item.quantity
FROM cost_rule rule
JOIN cost_rule_item item ON item.cost_rule_id = rule.id
WHERE rule.owner_type = 'LONG_TASK'
  AND rule.enabled = 1
  AND item.enabled = 1
  AND NOT (
      item.target_type = 'CURRENCY'
      AND item.target_code = 'SPIRIT_STONE'
      AND item.quantity > 0
  )
ORDER BY rule.owner_code, item.id;

SELECT '6. long task cost switch' AS check_name;

SELECT config_key, config_value, enabled
FROM game_config
WHERE config_key = 'cost.long-task.enabled';
