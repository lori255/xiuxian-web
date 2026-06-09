-- V57 功法获取渠道：技能书作为物品流通，来源继续复用物品来源推导。

CREATE TABLE IF NOT EXISTS skill_manual (
    id BIGINT PRIMARY KEY COMMENT '主键',
    skill_id BIGINT NOT NULL COMMENT '解锁的技能 ID',
    item_template_id BIGINT NOT NULL COMMENT '技能书物品模板 ID',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_skill_manual_skill (skill_id),
    UNIQUE KEY uk_skill_manual_item (item_template_id),
    INDEX idx_skill_manual_enabled (enabled),
    CONSTRAINT fk_skill_manual_skill FOREIGN KEY (skill_id) REFERENCES skill(id) ON DELETE CASCADE,
    CONSTRAINT fk_skill_manual_item FOREIGN KEY (item_template_id) REFERENCES item_template(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='技能书与技能映射表';

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, description, enabled)
SELECT
    100000 + s.id AS id,
    CONCAT('SKILL_MANUAL_', s.code) AS code,
    CONCAT(s.name, '玉简') AS name,
    'SKILL_MANUAL' AS item_type,
    CASE
        WHEN s.realm_required = 'NASCHANT_SOUL' THEN CASE WHEN s.type IN ('PASSIVE', 'CONTROL') THEN 'LEGENDARY' ELSE 'EPIC' END
        WHEN s.realm_required = 'GOLDEN_CORE' THEN CASE WHEN s.type IN ('PASSIVE', 'CONTROL') THEN 'EPIC' ELSE 'RARE' END
        WHEN s.realm_required = 'FOUNDATION' THEN CASE WHEN s.type IN ('PASSIVE', 'CONTROL') THEN 'RARE' ELSE 'UNCOMMON' END
        ELSE CASE WHEN s.type IN ('PASSIVE', 'CONTROL') THEN 'UNCOMMON' ELSE 'COMMON' END
    END AS rarity,
    s.realm_required,
    JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'UNLOCK_SKILL'))) AS effect_json,
    CONCAT('记载「', s.name, '」的功法玉简。使用后若境界足够，可直接领悟该功法。') AS description,
    1 AS enabled
FROM skill s
WHERE s.enabled = 1
  AND s.element <> 'BEAST'
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO skill_manual (id, skill_id, item_template_id, enabled)
SELECT
    5700000000000000000 + s.id AS id,
    s.id AS skill_id,
    item.id AS item_template_id,
    1 AS enabled
FROM skill s
JOIN item_template item ON item.code = CONCAT('SKILL_MANUAL_', s.code)
WHERE s.enabled = 1
  AND s.element <> 'BEAST'
ON DUPLICATE KEY UPDATE
    skill_id = VALUES(skill_id),
    item_template_id = VALUES(item_template_id),
    enabled = VALUES(enabled);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
SELECT
    5710000000000000000 + s.id AS id,
    CASE s.realm_required
        WHEN 'NASCHANT_SOUL' THEN 7
        WHEN 'GOLDEN_CORE' THEN 5
        WHEN 'FOUNDATION' THEN 3
        ELSE 1
    END AS sect_level_required,
    item.id AS item_template_id,
    CASE s.realm_required
        WHEN 'NASCHANT_SOUL' THEN 900
        WHEN 'GOLDEN_CORE' THEN 520
        WHEN 'FOUNDATION' THEN 260
        ELSE 120
    END * CASE WHEN s.type IN ('PASSIVE', 'CONTROL') THEN 2 ELSE 1 END AS cost_contribution,
    1 AS weekly_limit,
    1 AS enabled
FROM skill s
JOIN item_template item ON item.code = CONCAT('SKILL_MANUAL_', s.code)
WHERE s.enabled = 1
  AND s.element <> 'BEAST'
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);

INSERT INTO merchant_offer_template (id, merchant_id, item_template_id, offer_type, pool_code, pool_chance_percent, stock_limit, rarity_weight, sort_order, enabled)
SELECT
    5720000000000000000 + s.id AS id,
    merchant.id AS merchant_id,
    item.id AS item_template_id,
    'DAILY_SPECIAL' AS offer_type,
    'SKILL_MANUAL' AS pool_code,
    CASE s.realm_required
        WHEN 'NASCHANT_SOUL' THEN 3
        WHEN 'GOLDEN_CORE' THEN 8
        WHEN 'FOUNDATION' THEN 18
        ELSE 30
    END AS pool_chance_percent,
    1 AS stock_limit,
    CASE s.realm_required
        WHEN 'NASCHANT_SOUL' THEN 2
        WHEN 'GOLDEN_CORE' THEN 6
        WHEN 'FOUNDATION' THEN 18
        ELSE 40
    END AS rarity_weight,
    5000 + s.id AS sort_order,
    1 AS enabled
FROM skill s
JOIN item_template item ON item.code = CONCAT('SKILL_MANUAL_', s.code)
JOIN merchant_template merchant ON merchant.code = 'QINGYUN_MERCHANT'
WHERE s.enabled = 1
  AND s.element <> 'BEAST'
ON DUPLICATE KEY UPDATE
    merchant_id = VALUES(merchant_id),
    item_template_id = VALUES(item_template_id),
    offer_type = VALUES(offer_type),
    pool_code = VALUES(pool_code),
    pool_chance_percent = VALUES(pool_chance_percent),
    stock_limit = VALUES(stock_limit),
    rarity_weight = VALUES(rarity_weight),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT
    5730000000000000000 + s.id AS id,
    node.id AS map_node_id,
    item.id AS item_template_id,
    'SKILL_MANUAL' AS drop_type,
    1 AS quantity_min,
    1 AS quantity_max,
    CASE s.realm_required
        WHEN 'NASCHANT_SOUL' THEN 1
        WHEN 'GOLDEN_CORE' THEN 1
        WHEN 'FOUNDATION' THEN 2
        ELSE 4
    END AS weight,
    1 AS enabled
FROM skill s
JOIN item_template item ON item.code = CONCAT('SKILL_MANUAL_', s.code)
JOIN map_node node ON node.code = CASE s.realm_required
    WHEN 'NASCHANT_SOUL' THEN 'CORE_LIGHT_DAIS_NODE'
    WHEN 'GOLDEN_CORE' THEN 'CORE_LIGHT_DAIS_NODE'
    WHEN 'FOUNDATION' THEN 'ANCIENT_RUINS_NODE'
    ELSE 'OUTER_SECT_HILL_NODE'
END
WHERE s.enabled = 1
  AND s.element <> 'BEAST'
ON DUPLICATE KEY UPDATE
    map_node_id = VALUES(map_node_id),
    item_template_id = VALUES(item_template_id),
    drop_type = VALUES(drop_type),
    quantity_min = VALUES(quantity_min),
    quantity_max = VALUES(quantity_max),
    weight = VALUES(weight),
    enabled = VALUES(enabled);
