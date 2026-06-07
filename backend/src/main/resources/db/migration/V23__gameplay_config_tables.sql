CREATE TABLE IF NOT EXISTS game_config (
    config_key VARCHAR(128) PRIMARY KEY,
    config_value VARCHAR(255) NOT NULL,
    description VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_game_config_enabled (enabled, config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS breakthrough_requirement (
    id BIGINT PRIMARY KEY,
    source_realm VARCHAR(32) NOT NULL,
    min_realm_level INT NOT NULL DEFAULT 9,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_breakthrough_requirement_item (source_realm, item_template_id),
    INDEX idx_breakthrough_requirement_realm (source_realm, enabled, sort_order),
    CONSTRAINT fk_breakthrough_requirement_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exploration_supply_template (
    id BIGINT PRIMARY KEY,
    item_template_id BIGINT NOT NULL,
    effect_code VARCHAR(64) NOT NULL,
    risk_reduction INT NOT NULL DEFAULT 0,
    max_quantity INT NOT NULL DEFAULT 1,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_exploration_supply_item (item_template_id),
    INDEX idx_exploration_supply_enabled (enabled, sort_order),
    CONSTRAINT fk_exploration_supply_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS spirit_root_change_config (
    id BIGINT PRIMARY KEY,
    target_root VARCHAR(32) NOT NULL UNIQUE,
    min_realm VARCHAR(32) NOT NULL,
    min_realm_level INT NOT NULL DEFAULT 1,
    spirit_stone_cost BIGINT NOT NULL DEFAULT 0,
    cooldown_hours INT NOT NULL DEFAULT 0,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_spirit_root_change_config_enabled (enabled, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS spirit_root_change_material (
    id BIGINT PRIMARY KEY,
    change_config_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_spirit_root_change_material_item (change_config_id, item_template_id),
    INDEX idx_spirit_root_change_material_config (change_config_id, enabled, sort_order),
    CONSTRAINT fk_spirit_root_change_material_config FOREIGN KEY (change_config_id) REFERENCES spirit_root_change_config(id),
    CONSTRAINT fk_spirit_root_change_material_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS merchant_offer_template (
    id BIGINT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    offer_type VARCHAR(24) NOT NULL,
    pool_code VARCHAR(32) NOT NULL,
    pool_chance_percent INT NOT NULL DEFAULT 100,
    stock_limit INT NOT NULL,
    rarity_weight INT NOT NULL DEFAULT 100,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_merchant_offer_template_item (merchant_id, item_template_id, offer_type),
    INDEX idx_merchant_offer_template_pool (merchant_id, offer_type, pool_code, enabled, sort_order),
    CONSTRAINT fk_merchant_offer_template_merchant FOREIGN KEY (merchant_id) REFERENCES merchant_template(id),
    CONSTRAINT fk_merchant_offer_template_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('equipment.repair.material_code', 'SPIRIT_HERB', '装备维修消耗材料物品码', 1),
    ('equipment.repair.durability_per_material', '20', '每份维修材料恢复的耐久缺口', 1),
    ('equipment.upgrade.material_code', 'WOLF_FANG', '装备强化消耗材料物品码', 1),
    ('exploration.intel.cost_spirit_stone', '18', '探索情报购买灵石价格', 1),
    ('exploration.intel.risk_reduction', '12', '探索情报降低风险百分比', 1),
    ('exploration.max_supplies', '1', '每次探索最多携带补给种类数', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO exploration_supply_template (id, item_template_id, effect_code, risk_reduction, max_quantity, sort_order, enabled)
SELECT 18201, item.id, 'CLARITY_GUARD', 8, 1, 10, 1
FROM item_template item
WHERE item.code = 'CLEAR_TOXIN_PILL'
ON DUPLICATE KEY UPDATE
    item_template_id = VALUES(item_template_id),
    effect_code = VALUES(effect_code),
    risk_reduction = VALUES(risk_reduction),
    max_quantity = VALUES(max_quantity),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

INSERT INTO breakthrough_requirement (id, source_realm, min_realm_level, item_template_id, quantity, sort_order, enabled)
SELECT seed.id, seed.source_realm, seed.min_realm_level, item.id, seed.quantity, seed.sort_order, seed.enabled
FROM (
    SELECT 18101 AS id, 'QI_REFINING' AS source_realm, 9 AS min_realm_level, 'BREAKTHROUGH_PILL' AS item_code, 1 AS quantity, 10 AS sort_order, 1 AS enabled
    UNION ALL SELECT 18102, 'FOUNDATION', 9, 'CORE_SEED_PILL', 1, 10, 1
    UNION ALL SELECT 18103, 'FOUNDATION', 9, 'ASH_HEART_CINDER', 1, 20, 1
    UNION ALL SELECT 18104, 'FOUNDATION', 9, 'RUIN_SWORD_FRAGMENT', 1, 30, 1
    UNION ALL SELECT 18105, 'GOLDEN_CORE', 9, 'MINOR_MERIDIAN_PILL', 2, 10, 1
    UNION ALL SELECT 18106, 'GOLDEN_CORE', 9, 'MIST_JADE_CHARM', 1, 20, 1
    UNION ALL SELECT 18107, 'GOLDEN_CORE', 9, 'RUIN_SWORD_FRAGMENT', 3, 30, 1
) seed
JOIN item_template item ON item.code = seed.item_code
ON DUPLICATE KEY UPDATE
    source_realm = VALUES(source_realm),
    min_realm_level = VALUES(min_realm_level),
    item_template_id = VALUES(item_template_id),
    quantity = VALUES(quantity),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

INSERT INTO spirit_root_change_config (id, target_root, min_realm, min_realm_level, spirit_stone_cost, cooldown_hours, sort_order, enabled)
VALUES
    (18301, 'THUNDER', 'FOUNDATION', 5, 5000, 168, 10, 1),
    (18302, 'ICE', 'FOUNDATION', 5, 5000, 168, 20, 1),
    (18303, 'HEAVENLY', 'GOLDEN_CORE', 1, 20000, 336, 30, 1),
    (18304, 'CHAOS', 'GOLDEN_CORE', 7, 50000, 720, 40, 1)
ON DUPLICATE KEY UPDATE
    target_root = VALUES(target_root),
    min_realm = VALUES(min_realm),
    min_realm_level = VALUES(min_realm_level),
    spirit_stone_cost = VALUES(spirit_stone_cost),
    cooldown_hours = VALUES(cooldown_hours),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

INSERT INTO spirit_root_change_material (id, change_config_id, item_template_id, quantity, sort_order, enabled)
SELECT seed.id, config.id, item.id, seed.quantity, seed.sort_order, seed.enabled
FROM (
    SELECT 18401 AS id, 'THUNDER' AS target_root, 'LIGHTNING_MARROW' AS item_code, 1 AS quantity, 10 AS sort_order, 1 AS enabled
    UNION ALL SELECT 18402, 'THUNDER', 'PURE_JADE_MARROW', 3, 20, 1
    UNION ALL SELECT 18403, 'THUNDER', 'SPIRIT_SEAL_TALISMAN', 2, 30, 1
    UNION ALL SELECT 18404, 'ICE', 'MYSTIC_ICE_CORE', 1, 10, 1
    UNION ALL SELECT 18405, 'ICE', 'PURE_JADE_MARROW', 3, 20, 1
    UNION ALL SELECT 18406, 'ICE', 'MERIDIAN_GUARD_PILL', 2, 30, 1
    UNION ALL SELECT 18407, 'HEAVENLY', 'HEAVEN_MARROW_CRYSTAL', 1, 10, 1
    UNION ALL SELECT 18408, 'HEAVENLY', 'CREATION_SPIRIT_DEW', 5, 20, 1
    UNION ALL SELECT 18409, 'CHAOS', 'CHAOS_SOURCE_CORE', 1, 10, 1
    UNION ALL SELECT 18410, 'CHAOS', 'FIVE_ELEMENT_ORIGIN', 5, 20, 1
    UNION ALL SELECT 18411, 'CHAOS', 'CREATION_SPIRIT_DEW', 10, 30, 1
) seed
JOIN spirit_root_change_config config ON config.target_root = seed.target_root
JOIN item_template item ON item.code = seed.item_code
ON DUPLICATE KEY UPDATE
    change_config_id = VALUES(change_config_id),
    item_template_id = VALUES(item_template_id),
    quantity = VALUES(quantity),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

INSERT INTO merchant_offer_template (id, merchant_id, item_template_id, offer_type, pool_code, pool_chance_percent, stock_limit, rarity_weight, sort_order, enabled)
SELECT seed.id, merchant.id, item.id, seed.offer_type, seed.pool_code, seed.pool_chance_percent, seed.stock_limit, seed.rarity_weight, seed.sort_order, seed.enabled
FROM (
    SELECT 17101 AS id, 'LOW_HEAL_PILL' AS item_code, 'NORMAL' AS offer_type, 'NORMAL' AS pool_code, 100 AS pool_chance_percent, 8 AS stock_limit, 100 AS rarity_weight, 10 AS sort_order, 1 AS enabled
    UNION ALL SELECT 17102, 'LOW_QI_PILL', 'NORMAL', 'NORMAL', 100, 6, 100, 20, 1
    UNION ALL SELECT 17103, 'CLEAR_TOXIN_PILL', 'NORMAL', 'NORMAL', 100, 4, 100, 30, 1
    UNION ALL SELECT 17104, 'SPIRIT_HERB', 'NORMAL', 'NORMAL', 100, 12, 100, 40, 1
    UNION ALL SELECT 17105, 'WARM_JADE_DEW', 'NORMAL', 'NORMAL', 100, 8, 100, 50, 1
    UNION ALL SELECT 17106, 'WOLF_FANG', 'DAILY_SPECIAL', 'COMMON', 100, 4, 100, 110, 1
    UNION ALL SELECT 17107, 'WATER_SPIRIT_SHELL', 'DAILY_SPECIAL', 'COMMON', 100, 4, 100, 120, 1
    UNION ALL SELECT 17108, 'SMALL_SPIRIT_STONE_POUCH', 'DAILY_SPECIAL', 'COMMON', 100, 3, 100, 130, 1
    UNION ALL SELECT 17109, 'MINOR_MERIDIAN_PILL', 'DAILY_SPECIAL', 'UNCOMMON', 30, 2, 30, 210, 1
    UNION ALL SELECT 17110, 'ASH_GUARD_POWDER', 'DAILY_SPECIAL', 'UNCOMMON', 30, 2, 30, 220, 1
    UNION ALL SELECT 17111, 'BLACK_IRON_ORE', 'DAILY_SPECIAL', 'UNCOMMON', 30, 4, 30, 230, 1
    UNION ALL SELECT 17112, 'MYSTIC_ICE_CORE', 'DAILY_SPECIAL', 'RARE', 8, 1, 8, 310, 1
    UNION ALL SELECT 17113, 'LIGHTNING_MARROW', 'DAILY_SPECIAL', 'RARE', 8, 1, 8, 320, 1
    UNION ALL SELECT 17114, 'PURE_JADE_MARROW', 'DAILY_SPECIAL', 'RARE', 8, 1, 8, 330, 1
    UNION ALL SELECT 17115, 'FIVE_ELEMENT_ORIGIN', 'DAILY_SPECIAL', 'EPIC', 2, 1, 2, 410, 1
    UNION ALL SELECT 17116, 'HEAVEN_MARROW_CRYSTAL', 'DAILY_SPECIAL', 'EPIC', 2, 1, 2, 420, 1
    UNION ALL SELECT 17117, 'CHAOS_SOURCE_CORE', 'DAILY_SPECIAL', 'EPIC', 2, 1, 2, 430, 1
) seed
JOIN merchant_template merchant ON merchant.code = 'QINGYUN_MERCHANT'
JOIN item_template item ON item.code = seed.item_code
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
