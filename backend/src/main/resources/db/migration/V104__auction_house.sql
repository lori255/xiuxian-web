-- 五期 A：拍卖行。
-- 每周一次的全服英式拍卖 + 第二大灵石回收器。周五开拍 48h 展示/竞价，周日截拍（防狙击顺延）。
-- 出价即冻结灵石、被超价退回；成交灵石销毁（回收）；竞价/截拍广播聊天 + 世界纪事。
-- 红线：不上架本命法宝主材（主材必须打周本，保住核心循环）。

-- ===== 1. 拍品池（后台可调） =====

CREATE TABLE IF NOT EXISTS auction_pool_item (
    id BIGINT PRIMARY KEY,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    start_price INT NOT NULL,
    weight INT NOT NULL DEFAULT 100,
    min_realm VARCHAR(32) NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_auction_pool_enabled (enabled, weight)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 2. 拍卖会与出价流水 =====

CREATE TABLE IF NOT EXISTS auction_lot (
    id BIGINT PRIMARY KEY,
    week_key VARCHAR(16) NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    start_price INT NOT NULL,
    current_bid INT NULL,
    current_bidder_id BIGINT NULL,
    preview_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'BIDDING',   -- PREVIEW/BIDDING/SETTLED/PASSED
    settled_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_auction_lot_week (week_key, status),
    INDEX idx_auction_lot_status_end (status, ends_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS auction_bid_log (
    id BIGINT PRIMARY KEY,
    lot_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    bid_amount INT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_auction_bid_lot (lot_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 3. 拍品池首批（加速但不独占；不含本命主材 NATAL_FORGE_BONE） =====
-- 用现有物品代表「高阶灵纹礼包/稀有道具」。起拍价按价值梯度。

INSERT INTO auction_pool_item (id, item_template_id, quantity, start_price, weight, min_realm, enabled)
SELECT 1040001, id, 10, 1500, 100, 'QI_REFINING', 1 FROM item_template WHERE code = 'FIRE_PATTERN_CRYSTAL' LIMIT 1;
INSERT INTO auction_pool_item (id, item_template_id, quantity, start_price, weight, min_realm, enabled)
SELECT 1040002, id, 10, 1500, 100, 'QI_REFINING', 1 FROM item_template WHERE code = 'WATER_PATTERN_PEARL' LIMIT 1;
INSERT INTO auction_pool_item (id, item_template_id, quantity, start_price, weight, min_realm, enabled)
SELECT 1040003, id, 10, 1400, 100, 'QI_REFINING', 1 FROM item_template WHERE code = 'GOLD_PATTERN_STONE' LIMIT 1;
INSERT INTO auction_pool_item (id, item_template_id, quantity, start_price, weight, min_realm, enabled)
SELECT 1040004, id, 3, 2200, 80, 'QI_REFINING', 1 FROM item_template WHERE code = 'PET_CAPTURE_ROPE' LIMIT 1;
INSERT INTO auction_pool_item (id, item_template_id, quantity, start_price, weight, min_realm, enabled)
SELECT 1040005, id, 2, 2600, 60, 'QI_REFINING', 1 FROM item_template WHERE code = 'PET_SKILL_PILL' LIMIT 1;

-- ===== 4. game_config =====

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('auction.weekly_lot_count', '4', '每周拍卖会拍品数量', 1),
    ('auction.bid_step_percent', '5', '最低加价百分比（出价须 ≥ 当前价 × (1+该值/100)，向上取整）', 1),
    ('auction.anti_snipe_minutes', '5', '截拍前该分钟内有出价则顺延的分钟数', 1),
    ('auction.anti_snipe_cap_minutes', '30', '防狙击顺延的最长累计分钟数', 1),
    ('auction.preview_hours', '48', '拍品展示/竞价时长（小时）', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
