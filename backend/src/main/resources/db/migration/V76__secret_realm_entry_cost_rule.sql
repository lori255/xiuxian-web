-- 阶段 4.7-D：秘境入场成本规则化第一轮
--
-- 只迁移 secret_realm_template.entry_cost_json 到 cost_rule / cost_rule_item(owner_type = SECRET_REALM_ENTRY)。
-- 不迁移 sect_task_template.cost_json，不迁移 long_task_template.cost_json。
-- 不删除 secret_realm_template.entry_cost_json。
-- cost.secret-realm-entry.enabled 默认 false，线上默认仍走旧 entry_cost_json 链路。

CREATE TABLE cost_rule (
    id BIGINT PRIMARY KEY,
    owner_type VARCHAR(32) NOT NULL,
    owner_id BIGINT NULL,
    owner_code VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    cost_mode VARCHAR(32) NOT NULL DEFAULT 'CONSUME_ALL',
    condition_rule_group_id BIGINT NULL,
    priority INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_cost_rule_owner (owner_type, owner_code),
    KEY idx_cost_rule_owner_enabled (owner_type, owner_code, enabled, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE cost_rule_item (
    id BIGINT PRIMARY KEY,
    cost_rule_id BIGINT NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_id BIGINT NULL,
    target_code VARCHAR(128) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    bind_type VARCHAR(32) NULL,
    condition_rule_group_id BIGINT NULL,
    priority INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_cost_rule_item_rule (cost_rule_id, enabled, priority),
    KEY idx_cost_rule_item_target (target_type, target_code, enabled),
    CONSTRAINT fk_cost_rule_item_rule FOREIGN KEY (cost_rule_id) REFERENCES cost_rule(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'cost.secret-realm-entry.enabled', 'false', '秘境入场成本是否启用 cost_rule 新执行链路', 1
WHERE NOT EXISTS (
    SELECT 1
    FROM game_config
    WHERE config_key = 'cost.secret-realm-entry.enabled'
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
    7600000000000000000 + ROW_NUMBER() OVER (ORDER BY realm.id, realm.code) AS id,
    'SECRET_REALM_ENTRY' AS owner_type,
    realm.id AS owner_id,
    realm.code AS owner_code,
    CONCAT(realm.name, '入场成本') AS name,
    'CONSUME_ALL' AS cost_mode,
    realm.id AS priority,
    1 AS enabled
FROM secret_realm_template realm
WHERE realm.enabled = 1
  AND JSON_TYPE(CAST(realm.entry_cost_json AS JSON)) = 'OBJECT'
  AND JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone') IS NOT NULL
  AND CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone')) AS UNSIGNED) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM cost_rule existing
      WHERE existing.owner_type = 'SECRET_REALM_ENTRY'
        AND existing.owner_code = realm.code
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
    7610000000000000000 + ROW_NUMBER() OVER (ORDER BY rule.id, rule.owner_code) AS id,
    rule.id AS cost_rule_id,
    'CURRENCY' AS target_type,
    NULL AS target_id,
    'SPIRIT_STONE' AS target_code,
    CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone')) AS UNSIGNED) AS quantity,
    NULL AS bind_type,
    10 AS priority,
    1 AS enabled
FROM secret_realm_template realm
JOIN cost_rule rule
  ON rule.owner_type = 'SECRET_REALM_ENTRY'
 AND rule.owner_code = realm.code
WHERE realm.enabled = 1
  AND JSON_TYPE(CAST(realm.entry_cost_json AS JSON)) = 'OBJECT'
  AND JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone') IS NOT NULL
  AND CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone')) AS UNSIGNED) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM cost_rule_item existing
      WHERE existing.cost_rule_id = rule.id
        AND existing.target_type = 'CURRENCY'
        AND existing.target_code = 'SPIRIT_STONE'
        AND existing.quantity = CAST(JSON_UNQUOTE(JSON_EXTRACT(realm.entry_cost_json, '$.spiritStone')) AS UNSIGNED)
  );
