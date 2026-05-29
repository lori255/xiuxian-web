CREATE TABLE IF NOT EXISTS sect (
    id BIGINT PRIMARY KEY,
    name VARCHAR(64) NOT NULL UNIQUE,
    level INT NOT NULL DEFAULT 1,
    fund BIGINT NOT NULL DEFAULT 0,
    notice VARCHAR(255) NOT NULL DEFAULT '',
    owner_player_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_sect_owner FOREIGN KEY (owner_player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sect_member (
    id BIGINT PRIMARY KEY,
    sect_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'MEMBER',
    contribution BIGINT NOT NULL DEFAULT 0,
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sect_member_player (player_id),
    UNIQUE KEY uk_sect_member_pair (sect_id, player_id),
    INDEX idx_sect_member_sect (sect_id, contribution),
    CONSTRAINT fk_sect_member_sect FOREIGN KEY (sect_id) REFERENCES sect(id),
    CONSTRAINT fk_sect_member_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sect_task_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    task_type VARCHAR(32) NOT NULL,
    cost_json JSON NOT NULL,
    reward_json JSON NOT NULL,
    contribution INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sect_task_enabled (enabled, task_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sect_shop_item (
    id BIGINT PRIMARY KEY,
    sect_level_required INT NOT NULL DEFAULT 1,
    item_template_id BIGINT NOT NULL,
    cost_contribution BIGINT NOT NULL,
    weekly_limit INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sect_shop_enabled (enabled, sect_level_required),
    CONSTRAINT fk_sect_shop_item_template FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
