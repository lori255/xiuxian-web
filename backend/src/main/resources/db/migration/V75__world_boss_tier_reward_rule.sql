-- 阶段 4.7-C：世界 Boss 贡献档位奖励规则化第一轮
--
-- 只迁移 world_boss_template.contribution_reward_json 到 world_boss_reward_tier
-- 与 reward_rule / reward_rule_item(owner_type = WORLD_BOSS_TIER)。
-- 不删除 world_boss_template.contribution_reward_json，不修改 RewardService.grant(rewardJson)。
-- reward.world-boss-tier.enabled 默认 false，线上默认仍走旧 rewardJson 链路。

CREATE TABLE world_boss_reward_tier (
    id BIGINT PRIMARY KEY,
    boss_template_id BIGINT NOT NULL,
    boss_code VARCHAR(64) NOT NULL,
    tier_code VARCHAR(64) NOT NULL,
    label VARCHAR(64) NOT NULL,
    min_damage BIGINT NOT NULL DEFAULT 0,
    min_percent DECIMAL(8,4) NOT NULL DEFAULT 0,
    reward_rule_id BIGINT NOT NULL,
    priority INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_world_boss_reward_tier (boss_code, tier_code),
    KEY idx_world_boss_reward_tier_boss (boss_code, enabled, priority),
    KEY idx_world_boss_reward_tier_rule (reward_rule_id),
    CONSTRAINT fk_world_boss_reward_tier_rule FOREIGN KEY (reward_rule_id) REFERENCES reward_rule(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'reward.world-boss-tier.enabled', 'false', '世界 Boss 贡献档位奖励是否启用 reward_rule 新执行链路', 1
WHERE NOT EXISTS (
    SELECT 1
    FROM game_config
    WHERE config_key = 'reward.world-boss-tier.enabled'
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
    7540000000000000000 + ROW_NUMBER() OVER (ORDER BY boss.id, boss.code, tier_spec.ordinality) AS id,
    'WORLD_BOSS_TIER' AS owner_type,
    boss.id AS owner_id,
    CONCAT(boss.code, ':', tier_spec.tier_code COLLATE utf8mb4_unicode_ci) AS owner_code,
    CONCAT(boss.name, COALESCE(NULLIF(tier_spec.label COLLATE utf8mb4_unicode_ci, ''), tier_spec.tier_code COLLATE utf8mb4_unicode_ci), '奖励') AS name,
    'GRANT_ALL' AS reward_mode,
    tier_spec.ordinality AS priority,
    1 AS enabled
FROM world_boss_template boss
JOIN JSON_TABLE(
    COALESCE(boss.contribution_reward_json, JSON_ARRAY()),
    '$[*]'
    COLUMNS (
        ordinality FOR ORDINALITY,
        tier_code VARCHAR(64) PATH '$.code',
        label VARCHAR(64) PATH '$.label' NULL ON EMPTY,
        reward_json JSON PATH '$.reward' NULL ON EMPTY
    )
) tier_spec
WHERE boss.enabled = 1
  AND tier_spec.tier_code IS NOT NULL
  AND TRIM(tier_spec.tier_code) <> ''
  AND JSON_TYPE(tier_spec.reward_json) = 'OBJECT'
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule existing
      WHERE existing.owner_type = 'WORLD_BOSS_TIER'
        AND existing.owner_code = CONCAT(boss.code, ':', tier_spec.tier_code COLLATE utf8mb4_unicode_ci)
  );

INSERT INTO world_boss_reward_tier (
    id,
    boss_template_id,
    boss_code,
    tier_code,
    label,
    min_damage,
    min_percent,
    reward_rule_id,
    priority,
    enabled
)
SELECT
    7550000000000000000 + ROW_NUMBER() OVER (ORDER BY boss.id, boss.code, tier_spec.ordinality) AS id,
    boss.id AS boss_template_id,
    boss.code AS boss_code,
    tier_spec.tier_code COLLATE utf8mb4_unicode_ci AS tier_code,
    COALESCE(NULLIF(tier_spec.label COLLATE utf8mb4_unicode_ci, ''), tier_spec.tier_code COLLATE utf8mb4_unicode_ci) AS label,
    GREATEST(0, COALESCE(tier_spec.min_damage, 0)) AS min_damage,
    GREATEST(0, COALESCE(tier_spec.min_percent, 0)) AS min_percent,
    rule.id AS reward_rule_id,
    tier_spec.ordinality AS priority,
    1 AS enabled
FROM world_boss_template boss
JOIN JSON_TABLE(
    COALESCE(boss.contribution_reward_json, JSON_ARRAY()),
    '$[*]'
    COLUMNS (
        ordinality FOR ORDINALITY,
        tier_code VARCHAR(64) PATH '$.code',
        label VARCHAR(64) PATH '$.label' NULL ON EMPTY,
        min_damage BIGINT PATH '$.minDamage' NULL ON EMPTY,
        min_percent DECIMAL(8,4) PATH '$.minPercent' NULL ON EMPTY,
        reward_json JSON PATH '$.reward' NULL ON EMPTY
    )
) tier_spec
JOIN reward_rule rule
  ON rule.owner_type = 'WORLD_BOSS_TIER'
 AND rule.owner_code = CONCAT(boss.code, ':', tier_spec.tier_code COLLATE utf8mb4_unicode_ci)
WHERE boss.enabled = 1
  AND tier_spec.tier_code IS NOT NULL
  AND TRIM(tier_spec.tier_code) <> ''
  AND JSON_TYPE(tier_spec.reward_json) = 'OBJECT'
  AND NOT EXISTS (
      SELECT 1
      FROM world_boss_reward_tier existing
      WHERE existing.boss_code = boss.code
        AND existing.tier_code = tier_spec.tier_code COLLATE utf8mb4_unicode_ci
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
    7560000000000000000 + ROW_NUMBER() OVER (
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
        CAST(JSON_UNQUOTE(JSON_EXTRACT(tier_spec.reward_json, '$.exp')) AS UNSIGNED) AS quantity,
        NULL AS bind_type,
        10 AS priority
    FROM world_boss_template boss
    JOIN JSON_TABLE(
        COALESCE(boss.contribution_reward_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            tier_code VARCHAR(64) PATH '$.code',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) tier_spec
    JOIN reward_rule rule
      ON rule.owner_type = 'WORLD_BOSS_TIER'
     AND rule.owner_code = CONCAT(boss.code, ':', tier_spec.tier_code COLLATE utf8mb4_unicode_ci)
    WHERE boss.enabled = 1
      AND tier_spec.tier_code IS NOT NULL
      AND TRIM(tier_spec.tier_code) <> ''
      AND JSON_TYPE(tier_spec.reward_json) = 'OBJECT'
      AND JSON_EXTRACT(tier_spec.reward_json, '$.exp') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(tier_spec.reward_json, '$.exp')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        rule.id AS reward_rule_id,
        'CURRENCY' AS target_type,
        NULL AS target_id,
        'SPIRIT_STONE' AS target_code,
        CAST(JSON_UNQUOTE(JSON_EXTRACT(tier_spec.reward_json, '$.spiritStone')) AS UNSIGNED) AS quantity,
        NULL AS bind_type,
        20 AS priority
    FROM world_boss_template boss
    JOIN JSON_TABLE(
        COALESCE(boss.contribution_reward_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            tier_code VARCHAR(64) PATH '$.code',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) tier_spec
    JOIN reward_rule rule
      ON rule.owner_type = 'WORLD_BOSS_TIER'
     AND rule.owner_code = CONCAT(boss.code, ':', tier_spec.tier_code COLLATE utf8mb4_unicode_ci)
    WHERE boss.enabled = 1
      AND tier_spec.tier_code IS NOT NULL
      AND TRIM(tier_spec.tier_code) <> ''
      AND JSON_TYPE(tier_spec.reward_json) = 'OBJECT'
      AND JSON_EXTRACT(tier_spec.reward_json, '$.spiritStone') IS NOT NULL
      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(tier_spec.reward_json, '$.spiritStone')) AS UNSIGNED) > 0

    UNION ALL

    SELECT
        rule.id AS reward_rule_id,
        'ITEM' AS target_type,
        item.id AS target_id,
        UPPER(parsed.raw_code) COLLATE utf8mb4_unicode_ci AS target_code,
        GREATEST(1, COALESCE(parsed.quantity, 1)) AS quantity,
        'BOUND' AS bind_type,
        100 + parsed.ordinality AS priority
    FROM world_boss_template boss
    JOIN JSON_TABLE(
        COALESCE(boss.contribution_reward_json, JSON_ARRAY()),
        '$[*]'
        COLUMNS (
            tier_code VARCHAR(64) PATH '$.code',
            reward_json JSON PATH '$.reward' NULL ON EMPTY
        )
    ) tier_spec
    JOIN reward_rule rule
      ON rule.owner_type = 'WORLD_BOSS_TIER'
     AND rule.owner_code = CONCAT(boss.code, ':', tier_spec.tier_code COLLATE utf8mb4_unicode_ci)
    JOIN JSON_TABLE(
        COALESCE(tier_spec.reward_json, JSON_OBJECT()),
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
    WHERE boss.enabled = 1
      AND tier_spec.tier_code IS NOT NULL
      AND TRIM(tier_spec.tier_code) <> ''
      AND JSON_TYPE(tier_spec.reward_json) = 'OBJECT'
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
