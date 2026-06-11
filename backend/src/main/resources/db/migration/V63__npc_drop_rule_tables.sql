-- ============================================================
-- 阶段 3.2：NPC 掉落规则表
--
-- 背景：
-- - npc_template.drop_table_json 仍由战斗掉落旧逻辑消费，本阶段不删除、不切换执行逻辑。
-- - 新增 drop_rule / drop_rule_item 作为 NPC 掉落“来源展示”的新权威数据源。
-- - 回填只初始化新表，不覆盖后续 GM/人工调整。
--
-- MySQL 8：使用 JSON_TABLE 从旧 drop_table_json 初始化 NPC 掉落规则。
-- ============================================================

CREATE TABLE drop_rule (
    id BIGINT PRIMARY KEY COMMENT '主键',
    owner_type VARCHAR(32) NOT NULL COMMENT '规则归属类型：NPC/MAP_NODE/SECRET_REALM/WORLD_BOSS 等',
    owner_id BIGINT NULL COMMENT '归属实体 ID；NPC 时对应 npc_template.id',
    owner_code VARCHAR(64) NULL COMMENT '归属实体 code，便于迁移期和管理端展示',
    name VARCHAR(128) NOT NULL COMMENT '规则名称',
    drop_mode VARCHAR(32) NOT NULL DEFAULT 'INDEPENDENT' COMMENT '掉落模式：INDEPENDENT 独立概率；WEIGHTED 权重池',
    roll_count_min INT NOT NULL DEFAULT 1 COMMENT '最小抽取次数',
    roll_count_max INT NOT NULL DEFAULT 1 COMMENT '最大抽取次数',
    condition_rule_group_id BIGINT NULL COMMENT '条件规则组 ID，后续 condition_rule 落地后使用',
    priority INT NOT NULL DEFAULT 0 COMMENT '展示和计算优先级',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    KEY idx_drop_rule_owner (owner_type, owner_id, enabled),
    KEY idx_drop_rule_owner_code (owner_type, owner_code, enabled),
    KEY idx_drop_rule_enabled (enabled, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='统一掉落规则表';

CREATE TABLE drop_rule_item (
    id BIGINT PRIMARY KEY COMMENT '主键',
    drop_rule_id BIGINT NOT NULL COMMENT '掉落规则 ID',
    target_type VARCHAR(32) NOT NULL COMMENT '目标类型：ITEM/CURRENCY/RESOURCE',
    target_id BIGINT NULL COMMENT '目标 ID；ITEM 时可对应 item_template.id，货币/资源可为空',
    target_code VARCHAR(64) NOT NULL COMMENT '目标 code；物品 code、货币 code、资源 code',
    probability DECIMAL(12, 6) NULL COMMENT '独立掉落概率，0-1；为空时可使用 weight',
    weight INT NULL COMMENT '权重池权重',
    quantity_min INT NOT NULL DEFAULT 1 COMMENT '最小数量',
    quantity_max INT NOT NULL DEFAULT 1 COMMENT '最大数量',
    guarantee_after INT NULL COMMENT '保底次数',
    realm_min VARCHAR(64) NULL COMMENT '最低境界限制',
    realm_max VARCHAR(64) NULL COMMENT '最高境界限制',
    bind_type VARCHAR(32) NULL COMMENT '绑定类型',
    condition_rule_group_id BIGINT NULL COMMENT '条件规则组 ID，后续 condition_rule 落地后使用',
    priority INT NOT NULL DEFAULT 0 COMMENT '展示和计算优先级',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_drop_rule_item_rule
        FOREIGN KEY (drop_rule_id) REFERENCES drop_rule(id)
        ON DELETE CASCADE,

    KEY idx_drop_rule_item_rule (drop_rule_id, enabled, priority),
    KEY idx_drop_rule_item_target (target_type, target_code, enabled),
    KEY idx_drop_rule_item_rule_target (drop_rule_id, target_type, target_code, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='统一掉落规则目标表';

-- 为还没有 NPC 掉落规则的 npc_template 初始化默认规则。
INSERT INTO drop_rule (
    id,
    owner_type,
    owner_id,
    owner_code,
    name,
    drop_mode,
    roll_count_min,
    roll_count_max,
    priority,
    enabled
)
SELECT
    6300000000000000000 + ROW_NUMBER() OVER (ORDER BY n.id) AS id,
    'NPC' AS owner_type,
    n.id AS owner_id,
    n.code AS owner_code,
    CONCAT(n.name, ' 掉落') AS name,
    'INDEPENDENT' AS drop_mode,
    1 AS roll_count_min,
    1 AS roll_count_max,
    0 AS priority,
    1 AS enabled
FROM npc_template n
WHERE n.drop_table_json IS NOT NULL
  AND JSON_VALID(n.drop_table_json)
  AND JSON_LENGTH(CASE WHEN JSON_VALID(n.drop_table_json) THEN n.drop_table_json ELSE JSON_ARRAY() END) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule dr
      WHERE dr.owner_type = 'NPC'
        AND dr.owner_id = n.id
  );

-- 从 npc_template.drop_table_json 初始化掉落项。
-- raw item 统一 UPPER；spirit_stone 特殊迁移为 CURRENCY；普通物品按 item_template.code 匹配。
INSERT INTO drop_rule_item (
    id,
    drop_rule_id,
    target_type,
    target_id,
    target_code,
    probability,
    weight,
    quantity_min,
    quantity_max,
    priority,
    enabled
)
SELECT
    6310000000000000000 + ROW_NUMBER() OVER (ORDER BY dr.id, jt.ord) AS id,
    dr.id AS drop_rule_id,
    CASE
        WHEN UPPER(jt.raw_item) = 'SPIRIT_STONE' THEN 'CURRENCY'
        ELSE 'ITEM'
    END AS target_type,
    CASE
        WHEN UPPER(jt.raw_item) = 'SPIRIT_STONE' THEN NULL
        ELSE it.id
    END AS target_id,
    CASE
        WHEN UPPER(jt.raw_item) = 'SPIRIT_STONE' THEN 'SPIRIT_STONE'
        WHEN it.code IS NOT NULL THEN it.code
        ELSE UPPER(jt.raw_item)
    END AS target_code,
    COALESCE(jt.chance, 1.000000) AS probability,
    NULL AS weight,
    GREATEST(COALESCE(jt.quantity, jt.min_quantity, 1), 1) AS quantity_min,
    GREATEST(COALESCE(jt.quantity, jt.max_quantity, jt.min_quantity, 1), GREATEST(COALESCE(jt.quantity, jt.min_quantity, 1), 1)) AS quantity_max,
    jt.ord AS priority,
    1 AS enabled
FROM npc_template n
JOIN drop_rule dr
  ON dr.owner_type = 'NPC'
 AND dr.owner_id = n.id
JOIN JSON_TABLE(
    CASE WHEN JSON_VALID(n.drop_table_json) THEN n.drop_table_json ELSE JSON_ARRAY() END,
    '$[*]' COLUMNS (
        raw_item VARCHAR(64) CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci PATH '$.item' NULL ON EMPTY,
        chance DECIMAL(12, 6) PATH '$.chance' NULL ON EMPTY,
        quantity INT PATH '$.quantity' NULL ON EMPTY,
        min_quantity INT PATH '$.min' NULL ON EMPTY,
        max_quantity INT PATH '$.max' NULL ON EMPTY,
        ord FOR ORDINALITY
    )
) jt ON TRUE
LEFT JOIN item_template it
  ON it.code = UPPER(jt.raw_item)
WHERE n.drop_table_json IS NOT NULL
  AND JSON_VALID(n.drop_table_json)
  AND jt.raw_item IS NOT NULL
  AND jt.raw_item <> ''
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule_item dri
      WHERE dri.drop_rule_id = dr.id
        AND dri.target_type = CASE
            WHEN UPPER(jt.raw_item) = 'SPIRIT_STONE' THEN 'CURRENCY'
            ELSE 'ITEM'
        END
        AND dri.target_code = CASE
            WHEN UPPER(jt.raw_item) = 'SPIRIT_STONE' THEN 'SPIRIT_STONE'
            WHEN it.code IS NOT NULL THEN it.code
            ELSE UPPER(jt.raw_item)
        END
        AND COALESCE(dri.probability, -1) = COALESCE(jt.chance, 1.000000)
        AND dri.quantity_min = GREATEST(COALESCE(jt.quantity, jt.min_quantity, 1), 1)
        AND dri.quantity_max = GREATEST(COALESCE(jt.quantity, jt.max_quantity, jt.min_quantity, 1), GREATEST(COALESCE(jt.quantity, jt.min_quantity, 1), 1))
  );
