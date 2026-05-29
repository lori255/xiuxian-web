CREATE TABLE IF NOT EXISTS player (
    id BIGINT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(128) NOT NULL,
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
    element VARCHAR(32) NOT NULL,
    damage INT NOT NULL DEFAULT 0,
    mp_cost INT NOT NULL DEFAULT 0,
    cooldown INT NOT NULL DEFAULT 0,
    realm_required VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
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
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_explore_state_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
