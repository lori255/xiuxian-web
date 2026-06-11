-- 阶段 4.7-G：宗门任务奖励规则化第一轮
--
-- 只迁移 sect_task_template.reward_json 到 reward_rule / reward_rule_item(owner_type = SECT_TASK)。
-- 不迁移 sect_task_template.cost_json，不修改 CostRuleConsumeService。
-- 不删除 sect_task_template.reward_json，不修改 RewardService.grant(rewardJson)。
-- reward.sect-task.enabled 默认 false，线上默认仍走旧 rewardJson 链路。

INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'reward.sect-task.enabled', 'false', '宗门任务奖励是否启用 reward_rule 新执行链路', 1
WHERE NOT EXISTS (
    SELECT 1
    FROM game_config
    WHERE config_key = 'reward.sect-task.enabled'
);

INSERT INTO reward_rule (
    id,
    owner_type,
    owner_id,
    owner_code,
    name,
    reward_mode,
    priority,
    enabled
)
SELECT
    7800000000000000000 + ROW_NUMBER() OVER (ORDER BY task.id, task.code) AS id,
    'SECT_TASK' AS owner_type,
    task.id AS owner_id,
    task.code AS owner_code,
    CONCAT(task.name, '任务奖励') AS name,
    'GRANT_ALL' AS reward_mode,
    task.id AS priority,
    1 AS enabled
FROM sect_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule existing
      WHERE existing.owner_type = 'SECT_TASK'
        AND existing.owner_code = task.code
  );

INSERT INTO reward_rule_item (
    id,
    reward_rule_id,
    target_type,
    target_id,
    target_code,
    quantity_min,
    quantity_max,
    bind_type,
    priority,
    enabled
)
SELECT
    7810000000000000000 + ROW_NUMBER() OVER (
        ORDER BY source.reward_rule_id, source.priority, source.target_type, source.target_code
    ) AS id,
    source.reward_rule_id,
    source.target_type,
    source.target_id,
    source.target_code,
    source.quantity,
    source.quantity,
    source.bind_type,
    source.priority,
    1 AS enabled
FROM (
    SELECT
        rule.id AS reward_rule_id,
        'STAT' AS target_type,
        NULL AS target_id,
        'EXP' AS target_code,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.exp')) AS UNSIGNED) AS quantity,
        NULL AS bind_type,
        10 AS priority
    FROM sect_task_template task
    JOIN reward_rule rule
      ON rule.owner_type = 'SECT_TASK'
     AND rule.owner_code = task.code
    WHERE task.enabled = 1
      AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
      AND JSON_EXTRACT(task.reward_json, '$.exp') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.exp')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        rule.id AS reward_rule_id,
        'CURRENCY' AS target_type,
        NULL AS target_id,
        'SPIRIT_STONE' AS target_code,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.spiritStone')) AS UNSIGNED) AS quantity,
        NULL AS bind_type,
        20 AS priority
    FROM sect_task_template task
    JOIN reward_rule rule
      ON rule.owner_type = 'SECT_TASK'
     AND rule.owner_code = task.code
    WHERE task.enabled = 1
      AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
      AND JSON_EXTRACT(task.reward_json, '$.spiritStone') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(task.reward_json, '$.spiritStone')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        rule.id AS reward_rule_id,
        'ITEM' AS target_type,
        item.id AS target_id,
        UPPER(CONVERT(parsed.raw_code USING utf8mb4)) COLLATE utf8mb4_unicode_ci AS target_code,
        GREATEST(1, COALESCE(parsed.quantity, 1)) AS quantity,
        'BOUND' AS bind_type,
        100 + parsed.ordinality AS priority
    FROM sect_task_template task
    JOIN reward_rule rule
      ON rule.owner_type = 'SECT_TASK'
     AND rule.owner_code = task.code
    JOIN JSON_TABLE(
        COALESCE(task.reward_json, JSON_OBJECT()),
        '$.items[*]'
        COLUMNS (
            ordinality FOR ORDINALITY,
            raw_code VARCHAR(128) PATH '$.code',
            quantity INT PATH '$.quantity' NULL ON EMPTY
        )
    ) parsed
    LEFT JOIN item_template item
      ON item.code = UPPER(CONVERT(parsed.raw_code USING utf8mb4)) COLLATE utf8mb4_unicode_ci
     AND item.enabled = 1
    WHERE task.enabled = 1
      AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
      AND parsed.raw_code IS NOT NULL
      AND TRIM(parsed.raw_code) <> ''
) source
WHERE source.quantity > 0
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule_item existing
      WHERE existing.reward_rule_id = source.reward_rule_id
        AND existing.target_type = source.target_type
        AND existing.target_code = source.target_code
        AND existing.quantity_min = source.quantity
        AND existing.quantity_max = source.quantity
  );
