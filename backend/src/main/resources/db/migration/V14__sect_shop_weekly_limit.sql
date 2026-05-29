CREATE TABLE IF NOT EXISTS player_sect_shop_purchase (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    sect_id BIGINT NOT NULL,
    shop_item_id BIGINT NOT NULL,
    week_start DATE NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_sect_shop_week (player_id, shop_item_id, week_start),
    INDEX idx_player_sect_shop_week (player_id, week_start),
    INDEX idx_player_sect_shop_sect (sect_id, week_start),
    CONSTRAINT fk_player_sect_shop_purchase_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_sect_shop_purchase_sect FOREIGN KEY (sect_id) REFERENCES sect(id),
    CONSTRAINT fk_player_sect_shop_purchase_item FOREIGN KEY (shop_item_id) REFERENCES sect_shop_item(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
