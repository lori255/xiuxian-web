-- 阶段 4.7-H：长期任务成本规则化第一轮
--
-- 只迁移 long_task_template.cost_json 到 cost_rule / cost_rule_item(owner_type = LONG_TASK)。
-- 不迁移 long_task_template.reward_json，不修改 RewardService.grant(rewardJson)。
-- 不删除 long_task_template.cost_json。
-- cost.long-task.enabled 默认 false，线上默认仍走旧 cost_json 链路。

INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'cost.long-task.enabled', 'false', '长期任务成本是否启用 cost_rule 新执行链路', 1
WHERE NOT EXISTS (
    SELECT 1
    FROM game_config
    WHERE config_key = 'cost.long-task.enabled'
);

INSERT INTO cost_rule (
    id,
    owner_type,
    owner_id,
    owner_code,
    name,
    cost_mode,
    priority,
    enabled
)
SELECT
    7900000000000000000 + ROW_NUMBER() OVER (ORDER BY task.id, task.code) AS id,
    'LONG_TASK' AS owner_type,
    task.id AS owner_id,
    task.code AS owner_code,
    CONCAT(task.name, '长期任务成本') AS name,
    'CONSUME_ALL' AS cost_mode,
    task.id AS priority,
    1 AS enabled
FROM long_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.cost_json AS JSON)) = 'OBJECT'
  AND JSON_EXTRACT(task.cost_json, '$.spiritStone') IS NOT NULL
  AND CAST(JSON_UNQUOTE(JSON_EXTRACT(task.cost_json, '$.spiritStone')) AS UNSIGNED) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM cost_rule existing
      WHERE existing.owner_type = 'LONG_TASK'
        AND existing.owner_code = task.code
  );

INSERT INTO cost_rule_item (
    id,
    cost_rule_id,
    target_type,
    target_id,
    target_code,
    quantity,
    bind_type,
    priority,
    enabled
)
SELECT
    7910000000000000000 + ROW_NUMBER() OVER (ORDER BY rule.id, rule.owner_code) AS id,
    rule.id AS cost_rule_id,
    'CURRENCY' AS target_type,
    NULL AS target_id,
    'SPIRIT_STONE' AS target_code,
    CAST(JSON_UNQUOTE(JSON_EXTRACT(task.cost_json, '$.spiritStone')) AS UNSIGNED) AS quantity,
    NULL AS bind_type,
    10 AS priority,
    1 AS enabled
FROM long_task_template task
JOIN cost_rule rule
  ON rule.owner_type = 'LONG_TASK'
 AND rule.owner_code = task.code
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.cost_json AS JSON)) = 'OBJECT'
  AND JSON_EXTRACT(task.cost_json, '$.spiritStone') IS NOT NULL
  AND CAST(JSON_UNQUOTE(JSON_EXTRACT(task.cost_json, '$.spiritStone')) AS UNSIGNED) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM cost_rule_item existing
      WHERE existing.cost_rule_id = rule.id
        AND existing.target_type = 'CURRENCY'
        AND existing.target_code = 'SPIRIT_STONE'
        AND existing.quantity = CAST(JSON_UNQUOTE(JSON_EXTRACT(task.cost_json, '$.spiritStone')) AS UNSIGNED)
  );
