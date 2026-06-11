-- 阶段 4.7-A：秘境步骤奖励规则化第一轮
--
-- 只迁移 secret_realm_template.drop_table_json 中每个 step.reward 到 reward_rule / reward_rule_item。
-- 不迁移 first_clear_reward_json，不迁移 entry_cost_json，不迁移 world_boss_template.contribution_reward_json。
-- 不删除 secret_realm_template.drop_table_json，不修改 RewardService.grant(rewardJson)。
-- reward.secret-realm-step.enabled 默认 false，线上默认仍走旧 rewardJson 链路。

INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'reward.secret-realm-step.enabled', 'false', '秘境步骤奖励是否启用 reward_rule 新执行链路', 1
WHERE NOT EXISTS (
    SELECT 1
    FROM game_config
    WHERE config_key = 'reward.secret-realm-step.enabled'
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
    7500000000000000000 + ROW_NUMBER() OVER (ORDER BY realm.id, realm.code, step_spec.step_no) AS id,
    'SECRET_REALM_STEP' AS owner_type,
    realm.id AS owner_id,
    CONCAT(realm.code, ':', step_spec.step_no) AS owner_code,
    CONCAT(realm.name, '第', step_spec.step_no, '层奖励') AS name,
    'GRANT_ALL' AS reward_mode,
    step_spec.step_no AS priority,
    1 AS enabled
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
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule existing
      WHERE existing.owner_type = 'SECRET_REALM_STEP'
        AND existing.owner_code = CONCAT(realm.code, ':', step_spec.step_no)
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
    7510000000000000000 + ROW_NUMBER() OVER (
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
        CAST(JSON_UNQUOTE(JSON_EXTRACT(step_spec.reward_json, '$.exp')) AS UNSIGNED) AS quantity,
        NULL AS bind_type,
        10 AS priority
    FROM secret_realm_template realm
    JOIN JSON_TABLE(
        COALESCE(realm.drop_table_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            step_no INT PATH '$.step',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) step_spec
    JOIN reward_rule rule
      ON rule.owner_type = 'SECRET_REALM_STEP'
     AND rule.owner_code = CONCAT(realm.code, ':', step_spec.step_no)
    WHERE realm.enabled = 1
      AND step_spec.step_no IS NOT NULL
      AND JSON_TYPE(step_spec.reward_json) = 'OBJECT'
      AND JSON_EXTRACT(step_spec.reward_json, '$.exp') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(step_spec.reward_json, '$.exp')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        rule.id AS reward_rule_id,
        'CURRENCY' AS target_type,
        NULL AS target_id,
        'SPIRIT_STONE' AS target_code,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(step_spec.reward_json, '$.spiritStone')) AS UNSIGNED) AS quantity,
        NULL AS bind_type,
        20 AS priority
    FROM secret_realm_template realm
    JOIN JSON_TABLE(
        COALESCE(realm.drop_table_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            step_no INT PATH '$.step',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) step_spec
    JOIN reward_rule rule
      ON rule.owner_type = 'SECRET_REALM_STEP'
     AND rule.owner_code = CONCAT(realm.code, ':', step_spec.step_no)
    WHERE realm.enabled = 1
      AND step_spec.step_no IS NOT NULL
      AND JSON_TYPE(step_spec.reward_json) = 'OBJECT'
      AND JSON_EXTRACT(step_spec.reward_json, '$.spiritStone') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(step_spec.reward_json, '$.spiritStone')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        rule.id AS reward_rule_id,
        'ITEM' AS target_type,
        item.id AS target_id,
        UPPER(parsed.raw_code) COLLATE utf8mb4_unicode_ci AS target_code,
        GREATEST(1, COALESCE(parsed.quantity, 1)) AS quantity,
        'BOUND' AS bind_type,
        100 + parsed.ordinality AS priority
    FROM secret_realm_template realm
    JOIN JSON_TABLE(
        COALESCE(realm.drop_table_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            step_no INT PATH '$.step',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) step_spec
    JOIN reward_rule rule
      ON rule.owner_type = 'SECRET_REALM_STEP'
     AND rule.owner_code = CONCAT(realm.code, ':', step_spec.step_no)
    JOIN JSON_TABLE(
        COALESCE(step_spec.reward_json, JSON_OBJECT()),
        '$.items[*]'
        COLUMNS (
            ordinality FOR ORDINALITY,
            raw_code VARCHAR(128) PATH '$.code',
            quantity INT PATH '$.quantity' NULL ON EMPTY
        )
    ) parsed
    LEFT JOIN item_template item
      ON item.code = UPPER(parsed.raw_code) COLLATE utf8mb4_unicode_ci
     AND item.enabled = 1
    WHERE realm.enabled = 1
      AND step_spec.step_no IS NOT NULL
      AND JSON_TYPE(step_spec.reward_json) = 'OBJECT'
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
