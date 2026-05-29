CREATE TABLE IF NOT EXISTS player (
    id BIGINT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(128) NOT NULL,
    role VARCHAR(24) NOT NULL DEFAULT 'PLAYER',
    nickname VARCHAR(64) NOT NULL,
    spirit_root VARCHAR(32) NOT NULL,
    realm VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    realm_level TINYINT NOT NULL DEFAULT 1,
    exp BIGINT NOT NULL DEFAULT 0,
    hp INT NOT NULL DEFAULT 120,
    max_hp INT NOT NULL DEFAULT 120,
    mp INT NOT NULL DEFAULT 80,
    max_mp INT NOT NULL DEFAULT 80,
    attack INT NOT NULL DEFAULT 18,
    defense INT NOT NULL DEFAULT 8,
    spirit_stone BIGINT NOT NULL DEFAULT 100,
    current_region_id BIGINT NULL,
    last_online_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cultivation_status VARCHAR(24) NOT NULL DEFAULT 'IDLE',
    cultivation_started_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    INDEX idx_player_realm (realm, realm_level),
    INDEX idx_player_region (current_region_id),
    INDEX idx_player_cultivation_status (cultivation_status, cultivation_started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS skill (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    type VARCHAR(32) NOT NULL,
    path_type VARCHAR(32) NOT NULL DEFAULT 'COMBAT',
    element VARCHAR(32) NOT NULL,
    damage INT NOT NULL DEFAULT 0,
    mp_cost INT NOT NULL DEFAULT 0,
    cooldown INT NOT NULL DEFAULT 0,
    realm_required VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    passive_effect_json JSON NULL,
    upgrade_cost_json JSON NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    description VARCHAR(255) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_skill (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    level TINYINT NOT NULL DEFAULT 1,
    exp BIGINT NOT NULL DEFAULT 0,
    equipped TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_skill (player_id, skill_id),
    CONSTRAINT fk_player_skill_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_skill_skill FOREIGN KEY (skill_id) REFERENCES skill(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS map_region (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    region_type VARCHAR(32) NOT NULL,
    min_realm VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    cultivation_rate DECIMAL(8,2) NOT NULL DEFAULT 1.00,
    risk_level TINYINT NOT NULL DEFAULT 1,
    description VARCHAR(255) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_state_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    summary VARCHAR(255) NOT NULL,
    modifier_json JSON NOT NULL,
    weight INT NOT NULL DEFAULT 1,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_world_state_template_enabled (enabled, weight)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_state_daily (
    id BIGINT PRIMARY KEY,
    state_date DATE NOT NULL,
    group_scope VARCHAR(64) NOT NULL DEFAULT 'GLOBAL',
    state_code VARCHAR(64) NOT NULL,
    generated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_world_state_daily_scope (state_date, group_scope),
    INDEX idx_world_state_daily_code (state_code),
    CONSTRAINT fk_world_state_daily_template FOREIGN KEY (state_code) REFERENCES world_state_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_chronicle (
    id BIGINT PRIMARY KEY,
    event_type VARCHAR(32) NOT NULL,
    player_id BIGINT NULL,
    title VARCHAR(128) NOT NULL,
    content VARCHAR(512) NOT NULL,
    payload_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_world_chronicle_time (created_at),
    INDEX idx_world_chronicle_type (event_type, created_at),
    INDEX idx_world_chronicle_player (player_id, created_at),
    CONSTRAINT fk_world_chronicle_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS npc_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    npc_type VARCHAR(32) NOT NULL,
    realm VARCHAR(32) NOT NULL,
    realm_level TINYINT NOT NULL DEFAULT 1,
    max_hp INT NOT NULL,
    max_mp INT NOT NULL,
    attack INT NOT NULL,
    defense INT NOT NULL,
    skills_json JSON NOT NULL,
    decision_tree_json JSON NOT NULL,
    drop_table_json JSON NOT NULL,
    profile_text VARCHAR(512) NOT NULL DEFAULT '',
    opening_line VARCHAR(255) NOT NULL DEFAULT '',
    defeat_line VARCHAR(255) NOT NULL DEFAULT '',
    victory_line VARCHAR(255) NOT NULL DEFAULT '',
    respawn_seconds INT NOT NULL DEFAULT 300,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS npc_spawn (
    id BIGINT PRIMARY KEY,
    template_id BIGINT NOT NULL,
    region_id BIGINT NOT NULL,
    max_count INT NOT NULL DEFAULT 1,
    respawn_seconds INT NOT NULL DEFAULT 300,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_npc_spawn_template FOREIGN KEY (template_id) REFERENCES npc_template(id),
    CONSTRAINT fk_npc_spawn_region FOREIGN KEY (region_id) REFERENCES map_region(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS battle_record (
    id BIGINT PRIMARY KEY,
    attacker_id BIGINT NOT NULL,
    defender_id BIGINT NULL,
    defender_npc_template_id BIGINT NULL,
    winner_id BIGINT NULL,
    battle_type VARCHAR(32) NOT NULL,
    battle_log_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_battle_record_attacker (attacker_id, created_at),
    INDEX idx_battle_record_winner (winner_id, created_at),
    CONSTRAINT fk_battle_record_attacker FOREIGN KEY (attacker_id) REFERENCES player(id),
    CONSTRAINT fk_battle_record_defender FOREIGN KEY (defender_id) REFERENCES player(id),
    CONSTRAINT fk_battle_record_npc FOREIGN KEY (defender_npc_template_id) REFERENCES npc_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS plunder_protection (
    id BIGINT PRIMARY KEY,
    defender_id BIGINT NOT NULL,
    attacker_id BIGINT NOT NULL,
    protect_until DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_plunder_pair (defender_id, attacker_id),
    INDEX idx_plunder_until (protect_until),
    CONSTRAINT fk_plunder_defender FOREIGN KEY (defender_id) REFERENCES player(id),
    CONSTRAINT fk_plunder_attacker FOREIGN KEY (attacker_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS daily_task_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    task_type VARCHAR(32) NOT NULL,
    target_count INT NOT NULL DEFAULT 1,
    reward_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_daily_task (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    task_code VARCHAR(64) NOT NULL,
    progress INT NOT NULL DEFAULT 0,
    claimed TINYINT NOT NULL DEFAULT 0,
    task_date DATE NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_daily_task (player_id, task_code, task_date),
    INDEX idx_player_daily_task_date (player_id, task_date),
    CONSTRAINT fk_player_daily_task_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_action_log (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    action_type VARCHAR(32) NOT NULL,
    action_value INT NOT NULL DEFAULT 1,
    detail_json JSON NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_player_action_day (player_id, action_type, created_at),
    CONSTRAINT fk_player_action_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS item_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    item_type VARCHAR(32) NOT NULL,
    rarity VARCHAR(24) NOT NULL,
    realm_required VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    effect_json JSON NOT NULL,
    source_text VARCHAR(255) NOT NULL,
    description VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_item (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    bind_status VARCHAR(24) NOT NULL DEFAULT 'BOUND',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_item (player_id, item_template_id, bind_status),
    CONSTRAINT fk_player_item_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_item_template FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS market_listing (
    id BIGINT PRIMARY KEY,
    seller_player_id BIGINT NOT NULL,
    buyer_player_id BIGINT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    estimate_unit_price BIGINT NOT NULL,
    tax_rate_percent INT NOT NULL DEFAULT 8,
    tax_amount BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'LISTED',
    listed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sold_at DATETIME NULL,
    canceled_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_market_listing_status (status, unit_price, listed_at),
    INDEX idx_market_listing_seller (seller_player_id, listed_at),
    INDEX idx_market_listing_buyer (buyer_player_id, sold_at),
    CONSTRAINT fk_market_listing_seller FOREIGN KEY (seller_player_id) REFERENCES player(id),
    CONSTRAINT fk_market_listing_buyer FOREIGN KEY (buyer_player_id) REFERENCES player(id),
    CONSTRAINT fk_market_listing_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS market_trade_record (
    id BIGINT PRIMARY KEY,
    listing_id BIGINT NOT NULL,
    seller_player_id BIGINT NOT NULL,
    buyer_player_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    total_price BIGINT NOT NULL,
    tax_rate_percent INT NOT NULL,
    tax_amount BIGINT NOT NULL,
    seller_income BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_market_trade_seller (seller_player_id, created_at),
    INDEX idx_market_trade_buyer (buyer_player_id, created_at),
    INDEX idx_market_trade_item (item_template_id, created_at),
    CONSTRAINT fk_market_trade_listing FOREIGN KEY (listing_id) REFERENCES market_listing(id),
    CONSTRAINT fk_market_trade_seller FOREIGN KEY (seller_player_id) REFERENCES player(id),
    CONSTRAINT fk_market_trade_buyer FOREIGN KEY (buyer_player_id) REFERENCES player(id),
    CONSTRAINT fk_market_trade_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_equipment (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    slot VARCHAR(32) NOT NULL,
    item_template_id BIGINT NOT NULL,
    level TINYINT NOT NULL DEFAULT 1,
    affix_json JSON NOT NULL,
    durability INT NOT NULL DEFAULT 100,
    max_durability INT NOT NULL DEFAULT 100,
    equipped_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_equipment_slot (player_id, slot),
    INDEX idx_player_equipment_template (item_template_id),
    CONSTRAINT fk_player_equipment_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_equipment_template FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_item_use_log (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    effect_result_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_item_use_player_time (player_id, created_at),
    INDEX idx_item_use_template (item_template_id, created_at),
    CONSTRAINT fk_item_use_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_item_use_template FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_status_effect (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    effect_code VARCHAR(64) NOT NULL,
    effect_name VARCHAR(64) NOT NULL,
    effect_type VARCHAR(32) NOT NULL,
    stack_count INT NOT NULL DEFAULT 1,
    effect_value INT NOT NULL DEFAULT 0,
    source_type VARCHAR(32) NOT NULL,
    source_id VARCHAR(64) NOT NULL,
    expires_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_status_effect (player_id, effect_code),
    INDEX idx_status_effect_player (player_id, effect_type, expires_at),
    CONSTRAINT fk_status_effect_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reward_record (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    source_id VARCHAR(64) NOT NULL,
    reward_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_reward_player_time (player_id, created_at),
    CONSTRAINT fk_reward_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS title_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    rarity VARCHAR(24) NOT NULL,
    attr_json JSON NOT NULL,
    source_text VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_title_template_enabled (enabled, rarity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS achievement_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    achievement_type VARCHAR(32) NOT NULL,
    condition_json JSON NOT NULL,
    reward_json JSON NOT NULL,
    title_code VARCHAR(64) NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_achievement_template_enabled (enabled, achievement_type),
    CONSTRAINT fk_achievement_template_title FOREIGN KEY (title_code) REFERENCES title_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_achievement (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    achievement_code VARCHAR(64) NOT NULL,
    progress INT NOT NULL DEFAULT 0,
    completed TINYINT NOT NULL DEFAULT 0,
    completed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_achievement (player_id, achievement_code),
    INDEX idx_player_achievement_completed (player_id, completed, completed_at),
    CONSTRAINT fk_player_achievement_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_achievement_template FOREIGN KEY (achievement_code) REFERENCES achievement_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_title (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    title_code VARCHAR(64) NOT NULL,
    equipped TINYINT NOT NULL DEFAULT 0,
    acquired_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_title (player_id, title_code),
    INDEX idx_player_title_equipped (player_id, equipped),
    CONSTRAINT fk_player_title_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_title_template FOREIGN KEY (title_code) REFERENCES title_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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

CREATE TABLE IF NOT EXISTS player_sect_task (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    sect_id BIGINT NOT NULL,
    task_code VARCHAR(64) NOT NULL,
    task_date DATE NOT NULL,
    completed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_sect_task_day (player_id, task_code, task_date),
    INDEX idx_player_sect_task_date (player_id, task_date),
    INDEX idx_player_sect_task_sect (sect_id, task_date),
    CONSTRAINT fk_player_sect_task_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_sect_task_sect FOREIGN KEY (sect_id) REFERENCES sect(id),
    CONSTRAINT fk_player_sect_task_template FOREIGN KEY (task_code) REFERENCES sect_task_template(code)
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

CREATE TABLE IF NOT EXISTS long_task_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    task_type VARCHAR(32) NOT NULL,
    duration_minutes INT NOT NULL,
    cost_json JSON NOT NULL,
    reward_json JSON NOT NULL,
    slot_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_long_task_template_enabled (enabled, task_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_long_task (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    template_code VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'RUNNING',
    slot_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    cost_json JSON NOT NULL,
    reward_json JSON NOT NULL,
    started_at DATETIME NOT NULL,
    finish_at DATETIME NOT NULL,
    claimed_at DATETIME NULL,
    canceled_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_long_task_status (player_id, status, finish_at),
    INDEX idx_player_long_task_template (template_code),
    CONSTRAINT fk_player_long_task_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_long_task_template FOREIGN KEY (template_code) REFERENCES long_task_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS facility_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    facility_type VARCHAR(32) NOT NULL,
    max_level INT NOT NULL DEFAULT 1,
    base_slot_count INT NOT NULL DEFAULT 0,
    upgrade_cost_json JSON NOT NULL,
    effect_json JSON NOT NULL,
    description VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_facility_template_enabled (enabled, facility_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_facility (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    facility_code VARCHAR(64) NOT NULL,
    level INT NOT NULL DEFAULT 1,
    slot_count INT NOT NULL DEFAULT 0,
    unlocked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_facility (player_id, facility_code),
    INDEX idx_player_facility_player (player_id, level),
    CONSTRAINT fk_player_facility_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_facility_template FOREIGN KEY (facility_code) REFERENCES facility_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS facility_slot (
    id BIGINT PRIMARY KEY,
    player_facility_id BIGINT NOT NULL,
    slot_index INT NOT NULL,
    slot_type VARCHAR(32) NOT NULL,
    unlocked TINYINT NOT NULL DEFAULT 1,
    occupied_task_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_facility_slot (player_facility_id, slot_index),
    INDEX idx_facility_slot_task (occupied_task_id),
    CONSTRAINT fk_facility_slot_facility FOREIGN KEY (player_facility_id) REFERENCES player_facility(id),
    CONSTRAINT fk_facility_slot_task FOREIGN KEY (occupied_task_id) REFERENCES player_long_task(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS facility_task (
    id BIGINT PRIMARY KEY,
    facility_code VARCHAR(64) NOT NULL,
    long_task_template_code VARCHAR(64) NOT NULL,
    required_level INT NOT NULL DEFAULT 1,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_facility_task (facility_code, long_task_template_code),
    INDEX idx_facility_task_template (long_task_template_code, enabled),
    CONSTRAINT fk_facility_task_facility FOREIGN KEY (facility_code) REFERENCES facility_template(code),
    CONSTRAINT fk_facility_task_template FOREIGN KEY (long_task_template_code) REFERENCES long_task_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exploration_event_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    region_id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    event_type VARCHAR(32) NOT NULL,
    description VARCHAR(255) NOT NULL,
    choices_json JSON NOT NULL,
    weight INT NOT NULL DEFAULT 10,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_explore_event_region (region_id, enabled),
    CONSTRAINT fk_explore_event_region FOREIGN KEY (region_id) REFERENCES map_region(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_exploration_session (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    region_id BIGINT NOT NULL,
    event_template_id BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    selected_choice VARCHAR(64) NULL,
    result_json JSON NULL,
    expires_at DATETIME NOT NULL,
    resolved_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_explore_session_player_status (player_id, status, expires_at),
    INDEX idx_explore_session_event (event_template_id),
    CONSTRAINT fk_explore_session_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_explore_session_region FOREIGN KEY (region_id) REFERENCES map_region(id),
    CONSTRAINT fk_explore_session_event FOREIGN KEY (event_template_id) REFERENCES exploration_event_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_exploration_state (
    player_id BIGINT PRIMARY KEY,
    state_date DATE NOT NULL,
    daily_limit INT NOT NULL DEFAULT 5,
    used_count INT NOT NULL DEFAULT 0,
    next_available_at DATETIME NULL,
    intel_region_id BIGINT NULL,
    intel_risk_reduction INT NOT NULL DEFAULT 0,
    intel_reward_hint VARCHAR(255) NOT NULL DEFAULT '',
    intel_expires_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_explore_state_intel (player_id, intel_region_id, intel_expires_at),
    CONSTRAINT fk_explore_state_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
