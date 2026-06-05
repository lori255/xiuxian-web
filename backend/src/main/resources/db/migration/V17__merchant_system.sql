CREATE TABLE IF NOT EXISTS merchant_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    buy_markup_percent INT NOT NULL DEFAULT 150,
    sell_discount_percent INT NOT NULL DEFAULT 55,
    daily_special_count INT NOT NULL DEFAULT 3,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_merchant_template_enabled (enabled, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS merchant_daily_offer (
    id BIGINT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    offer_type VARCHAR(24) NOT NULL,
    buy_price BIGINT NOT NULL,
    sell_price BIGINT NOT NULL,
    estimate_unit_price BIGINT NOT NULL,
    stock_limit INT NOT NULL,
    remaining_stock INT NOT NULL,
    refresh_date DATE NOT NULL,
    rarity_weight INT NOT NULL DEFAULT 100,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_merchant_offer_day (merchant_id, item_template_id, offer_type, refresh_date),
    INDEX idx_merchant_offer_day_type (merchant_id, refresh_date, offer_type, enabled),
    INDEX idx_merchant_offer_item (item_template_id, refresh_date),
    CONSTRAINT fk_merchant_offer_merchant FOREIGN KEY (merchant_id) REFERENCES merchant_template(id),
    CONSTRAINT fk_merchant_offer_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS merchant_trade_record (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    merchant_id BIGINT NOT NULL,
    offer_id BIGINT NULL,
    item_template_id BIGINT NOT NULL,
    trade_type VARCHAR(16) NOT NULL,
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    total_price BIGINT NOT NULL,
    estimate_unit_price BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_merchant_trade_player (player_id, created_at),
    INDEX idx_merchant_trade_merchant (merchant_id, created_at),
    INDEX idx_merchant_trade_item (item_template_id, created_at),
    CONSTRAINT fk_merchant_trade_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_merchant_trade_merchant FOREIGN KEY (merchant_id) REFERENCES merchant_template(id),
    CONSTRAINT fk_merchant_trade_offer FOREIGN KEY (offer_id) REFERENCES merchant_daily_offer(id),
    CONSTRAINT fk_merchant_trade_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO merchant_template (id, code, name, description, buy_markup_percent, sell_discount_percent, daily_special_count, enabled)
VALUES
    (17001, 'QINGYUN_MERCHANT', '青云行商', '青云坊外的系统商人，高价售卖稳定补给，低价回收常见战利品。', 150, 55, 3, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    buy_markup_percent = VALUES(buy_markup_percent),
    sell_discount_percent = VALUES(sell_discount_percent),
    daily_special_count = VALUES(daily_special_count),
    enabled = VALUES(enabled);
