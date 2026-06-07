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

CREATE TABLE IF NOT EXISTS path_template (
    code VARCHAR(32) PRIMARY KEY,
    name VARCHAR(32) NOT NULL,
    description VARCHAR(255) NOT NULL,
    bonus_json JSON NOT NULL,
    exploration_bonus_json JSON NOT NULL,
    combat_style_json JSON NOT NULL,
    unlock_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_path_template_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_path (
    player_id BIGINT PRIMARY KEY,
    path_code VARCHAR(32) NOT NULL,
    level INT NOT NULL DEFAULT 1,
    exp BIGINT NOT NULL DEFAULT 0,
    selected_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_player_path_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_path_template FOREIGN KEY (path_code) REFERENCES path_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO path_template (code, name, description, bonus_json, exploration_bonus_json, combat_style_json, unlock_json, enabled)
VALUES
    ('SWORD', '剑修', '以剑意和爆发压制对手，适合挑战强敌和处理遗迹残影。', JSON_OBJECT('attackPercent', 6), JSON_OBJECT('tags', JSON_ARRAY('遗迹', '剑痕')), JSON_OBJECT('style', '爆发', 'recommendedSkillPaths', JSON_ARRAY('COMBAT')), JSON_OBJECT('realm', 'QI_REFINING', 'realmLevel', 3), 1),
    ('BODY', '体修', '以气血和筋骨承受风险，适合高危地块、秘境容错和持久战。', JSON_OBJECT('hpPercent', 8, 'defensePercent', 4), JSON_OBJECT('tags', JSON_ARRAY('高风险', '荒原')), JSON_OBJECT('style', '承伤', 'recommendedSkillPaths', JSON_ARRAY('BODY', 'DEFENSE')), JSON_OBJECT('realm', 'QI_REFINING', 'realmLevel', 3), 1),
    ('ALCHEMY', '丹修', '擅长辨药、控丹毒和补给循环，适合灵草、毒瘴和坊市供给。', JSON_OBJECT('mpPercent', 4), JSON_OBJECT('tags', JSON_ARRAY('灵草', '丹药')), JSON_OBJECT('style', '续航', 'recommendedSkillPaths', JSON_ARRAY('HEAL', 'TUNA')), JSON_OBJECT('realm', 'QI_REFINING', 'realmLevel', 3), 1),
    ('SPELL', '法修', '重视灵力调度和五行术法，适合阵法、元素地形和控制战斗。', JSON_OBJECT('mpPercent', 8), JSON_OBJECT('tags', JSON_ARRAY('阵法', '五行')), JSON_OBJECT('style', '控场', 'recommendedSkillPaths', JSON_ARRAY('COMBAT', 'CONTROL', 'DEFENSE')), JSON_OBJECT('realm', 'QI_REFINING', 'realmLevel', 3), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    bonus_json = VALUES(bonus_json),
    exploration_bonus_json = VALUES(exploration_bonus_json),
    combat_style_json = VALUES(combat_style_json),
    unlock_json = VALUES(unlock_json),
    enabled = VALUES(enabled);

CREATE TABLE IF NOT EXISTS map_region (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    parent_id BIGINT NULL,
    name VARCHAR(64) NOT NULL,
    hierarchy_type VARCHAR(32) NOT NULL DEFAULT 'ZONE',
    region_type VARCHAR(32) NOT NULL,
    min_realm VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    cultivation_rate DECIMAL(8,2) NOT NULL DEFAULT 1.00,
    risk_level TINYINT NOT NULL DEFAULT 1,
    description VARCHAR(255) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_map_region_parent (parent_id, hierarchy_type, sort_order),
    CONSTRAINT fk_map_region_parent FOREIGN KEY (parent_id) REFERENCES map_region(id)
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

CREATE TABLE IF NOT EXISTS world_boss_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    realm VARCHAR(32) NOT NULL,
    max_hp BIGINT NOT NULL,
    attack INT NOT NULL DEFAULT 0,
    defense INT NOT NULL DEFAULT 0,
    duration_hours INT NOT NULL DEFAULT 72,
    attack_cooldown_seconds INT NOT NULL DEFAULT 0,
    npc_template_id BIGINT NULL,
    contribution_reward_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_world_boss_template_enabled (enabled, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_boss_spawn (
    id BIGINT PRIMARY KEY,
    boss_code VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    max_hp BIGINT NOT NULL,
    remaining_hp BIGINT NOT NULL,
    started_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    defeated_at DATETIME NULL,
    killer_player_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_world_boss_spawn_active (status, ends_at),
    INDEX idx_world_boss_spawn_boss (boss_code, started_at),
    INDEX idx_world_boss_spawn_killer (killer_player_id),
    CONSTRAINT fk_world_boss_spawn_template FOREIGN KEY (boss_code) REFERENCES world_boss_template(code),
    CONSTRAINT fk_world_boss_spawn_killer FOREIGN KEY (killer_player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_boss_contribution (
    id BIGINT PRIMARY KEY,
    spawn_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    damage BIGINT NOT NULL DEFAULT 0,
    attack_count INT NOT NULL DEFAULT 0,
    last_attack_at DATETIME NULL,
    reward_claimed TINYINT NOT NULL DEFAULT 0,
    claimed_tier VARCHAR(64) NULL,
    reward_claimed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_world_boss_contribution_player (spawn_id, player_id),
    INDEX idx_world_boss_contribution_rank (spawn_id, damage),
    INDEX idx_world_boss_contribution_player (player_id, updated_at),
    CONSTRAINT fk_world_boss_contribution_spawn FOREIGN KEY (spawn_id) REFERENCES world_boss_spawn(id),
    CONSTRAINT fk_world_boss_contribution_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_boss_attack_log (
    id BIGINT PRIMARY KEY,
    spawn_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    battle_room_id VARCHAR(64) NULL,
    damage BIGINT NOT NULL,
    boss_remaining_hp BIGINT NOT NULL,
    settled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_world_boss_attack_room (battle_room_id),
    INDEX idx_world_boss_attack_spawn (spawn_id, created_at),
    INDEX idx_world_boss_attack_player (player_id, created_at),
    CONSTRAINT fk_world_boss_attack_spawn FOREIGN KEY (spawn_id) REFERENCES world_boss_spawn(id),
    CONSTRAINT fk_world_boss_attack_player FOREIGN KEY (player_id) REFERENCES player(id)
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

CREATE TABLE IF NOT EXISTS battle_room_state (
    room_id VARCHAR(64) PRIMARY KEY,
    player_id BIGINT NOT NULL,
    defender_player_id BIGINT NULL,
    source_type VARCHAR(64) NOT NULL DEFAULT 'DIRECT',
    source_id VARCHAR(128) NULL,
    status VARCHAR(24) NOT NULL,
    turn_deadline DATETIME NULL,
    room_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_battle_room_state_player (player_id, status, updated_at),
    INDEX idx_battle_room_state_defender (defender_player_id, status, updated_at),
    INDEX idx_battle_room_state_timeout (status, turn_deadline)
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
    realm_required VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    condition_json JSON NULL,
    reward_json JSON NOT NULL,
    recommendation_title VARCHAR(64) NOT NULL DEFAULT '',
    route_target VARCHAR(255) NOT NULL DEFAULT '',
    short_desc VARCHAR(512) NOT NULL DEFAULT '',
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

CREATE TABLE IF NOT EXISTS item_alias (
    alias_code VARCHAR(64) PRIMARY KEY,
    canonical_code VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_item_alias_enabled (enabled, canonical_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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

CREATE TABLE IF NOT EXISTS spirit_root_change_record (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    from_root VARCHAR(32) NOT NULL,
    to_root VARCHAR(32) NOT NULL,
    cost_json JSON NOT NULL,
    status VARCHAR(24) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_spirit_root_change_player_time (player_id, created_at),
    CONSTRAINT fk_spirit_root_change_player FOREIGN KEY (player_id) REFERENCES player(id)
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

CREATE TABLE IF NOT EXISTS profession_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_profession (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    profession_code VARCHAR(64) NOT NULL,
    level INT NOT NULL DEFAULT 1,
    exp BIGINT NOT NULL DEFAULT 0,
    selected TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_profession (player_id, profession_code),
    INDEX idx_player_profession_player (player_id),
    CONSTRAINT fk_player_profession_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recipe_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    profession_code VARCHAR(64) NOT NULL,
    name VARCHAR(64) NOT NULL,
    min_level INT NOT NULL DEFAULT 1,
    input_json JSON NOT NULL,
    output_json JSON NOT NULL,
    usage_tags_json JSON NOT NULL,
    success_rate_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_recipe_profession (profession_code, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS craft_session (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    recipe_code VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'SUCCESS',
    input_snapshot_json JSON NOT NULL,
    result_json JSON NOT NULL,
    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at DATETIME NULL,
    INDEX idx_craft_session_player (player_id, finished_at),
    CONSTRAINT fk_craft_session_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO profession_template (id, code, name, description, enabled)
VALUES
    (12001, 'ALCHEMY', '炼丹', '以灵草、灵露和妖兽材料炼制修炼、探索与战斗补给。', 1),
    (12002, 'ARTIFACT', '炼器', '以矿石和战斗掉落修补、强化或打造装备。', 1),
    (12003, 'TALISMAN', '制符', '以符纸、灵墨和残页制作探索与战斗一次性符箓。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO recipe_template (id, code, profession_code, name, min_level, input_json, output_json, usage_tags_json, success_rate_json, enabled)
VALUES
    (12101, 'LOW_HEAL_PILL_RECIPE', 'ALCHEMY', '炼制小还丹', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_HEAL_PILL', 'quantity', 1)), 'professionExp', 12),
        JSON_ARRAY('探索补给', '战斗恢复', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12102, 'LOW_QI_PILL_RECIPE', 'ALCHEMY', '炼制凝气丹', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 3)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1)), 'professionExp', 16),
        JSON_ARRAY('战斗补给', '突破准备', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12103, 'BONE_TEMPERING_POWDER_RECIPE', 'ALCHEMY', '炼制淬骨散', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'WOLF_FANG', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'BONE_TEMPERING_POWDER', 'quantity', 1)), 'professionExp', 18),
        JSON_ARRAY('战斗掉落', '体魄温养', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12104, 'SHADOW_RETREAT_TALISMAN_RECIPE', 'TALISMAN', '绘制遁影符', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1)), 'professionExp', 18),
        JSON_ARRAY('战斗补给', '撤退保护', '一次性符箓'),
        JSON_OBJECT('base', 100),
        1),
    (12105, 'WATER_SHELL_MERIDIAN_RECIPE', 'ALCHEMY', '调制水贝通脉丸', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1)), 'professionExp', 22),
        JSON_ARRAY('突破准备', '水系调和', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12106, 'BLACK_IRON_AXE_RECIPE', 'ARTIFACT', '锻造黑铁矿斧', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 3), JSON_OBJECT('code', 'WOLF_FANG', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_AXE', 'quantity', 1)), 'professionExp', 24),
        JSON_ARRAY('炼器', '矿脉材料', '战斗装备'),
        JSON_OBJECT('base', 100),
        1),
    (12107, 'FLAME_BONE_ARMOR_RECIPE', 'ARTIFACT', '缝炼炎骨甲', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 2), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1)), 'professionExp', 32),
        JSON_ARRAY('筑基护甲', '火系材料', '高风险探索'),
        JSON_OBJECT('base', 100),
        1),
    (12108, 'WARM_JADE_DEW_RECIPE', 'ALCHEMY', '调制温玉露', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2), JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1)), 'professionExp', 14),
        JSON_ARRAY('补给调和', '灵露材料', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12109, 'VEIN_STABILIZING_PILL_RECIPE', 'ALCHEMY', '炼制固脉丹', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'VEIN_STABILIZING_PILL', 'quantity', 1)), 'professionExp', 28),
        JSON_ARRAY('突破准备', '经脉稳固', '秘境前调息'),
        JSON_OBJECT('base', 100),
        1),
    (12110, 'STREAM_JADE_CHARM_RECIPE', 'TALISMAN', '绘制溪玉符坠', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1), JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'STREAM_JADE_CHARM', 'quantity', 1)), 'professionExp', 26),
        JSON_ARRAY('探索护身', '水系调和', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12111, 'FIRE_CALM_POWDER_RECIPE', 'ALCHEMY', '炼制伏火散', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1), JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_CALM_POWDER', 'quantity', 1)), 'professionExp', 30),
        JSON_ARRAY('炎荒准备', '火骨材料', '筑基前护持'),
        JSON_OBJECT('base', 100),
        1),
    (12112, 'STONE_VEIN_SAND_RECIPE', 'ARTIFACT', '筛炼脉纹石砂', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 2)), 'professionExp', 20),
        JSON_ARRAY('炼器', '矿脉材料', '宗门采集'),
        JSON_OBJECT('base', 100),
        1),
    (12124, 'CORE_PATTERN_TALISMAN_RECIPE', 'TALISMAN', '绘制丹纹护符', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2), JSON_OBJECT('code', 'ASH_RESONANCE_BELL', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1)), 'professionExp', 86),
        JSON_ARRAY('金丹初期', '丹纹稳压', '制符护身'),
        JSON_OBJECT('base', 100),
        1),
    (12125, 'CORE_PATTERN_SETTLED_CHARM_RECIPE', 'TALISMAN', '重调丹纹定佩', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_SETTLED_CHARM', 'quantity', 1)), 'professionExp', 94),
        JSON_ARRAY('金丹初期', '丹纹回廊', '制符护身'),
        JSON_OBJECT('base', 100),
        1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_level = VALUES(min_level),
    input_json = VALUES(input_json),
    output_json = VALUES(output_json),
    usage_tags_json = VALUES(usage_tags_json),
    success_rate_json = VALUES(success_rate_json),
    enabled = VALUES(enabled);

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

CREATE TABLE IF NOT EXISTS market_buy_order (
    id BIGINT PRIMARY KEY,
    buyer_player_id BIGINT NOT NULL,
    seller_player_id BIGINT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    estimate_unit_price BIGINT NOT NULL,
    tax_rate_percent INT NOT NULL DEFAULT 8,
    tax_amount BIGINT NOT NULL DEFAULT 0,
    escrow_amount BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    intent_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    intent_text VARCHAR(128) NOT NULL DEFAULT '',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    filled_at DATETIME NULL,
    canceled_at DATETIME NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_market_buy_order_status (status, unit_price, created_at),
    INDEX idx_market_buy_order_buyer (buyer_player_id, created_at),
    INDEX idx_market_buy_order_seller (seller_player_id, filled_at),
    INDEX idx_market_buy_order_item (item_template_id, status),
    CONSTRAINT fk_market_buy_order_buyer FOREIGN KEY (buyer_player_id) REFERENCES player(id),
    CONSTRAINT fk_market_buy_order_seller FOREIGN KEY (seller_player_id) REFERENCES player(id),
    CONSTRAINT fk_market_buy_order_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS market_buy_order_trade_record (
    id BIGINT PRIMARY KEY,
    buy_order_id BIGINT NOT NULL,
    buyer_player_id BIGINT NOT NULL,
    seller_player_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    total_price BIGINT NOT NULL,
    tax_rate_percent INT NOT NULL,
    tax_amount BIGINT NOT NULL,
    seller_income BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_buy_order_trade_seller (seller_player_id, created_at),
    INDEX idx_buy_order_trade_buyer (buyer_player_id, created_at),
    INDEX idx_buy_order_trade_item (item_template_id, created_at),
    CONSTRAINT fk_buy_order_trade_order FOREIGN KEY (buy_order_id) REFERENCES market_buy_order(id),
    CONSTRAINT fk_buy_order_trade_buyer FOREIGN KEY (buyer_player_id) REFERENCES player(id),
    CONSTRAINT fk_buy_order_trade_seller FOREIGN KEY (seller_player_id) REFERENCES player(id),
    CONSTRAINT fk_buy_order_trade_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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

CREATE TABLE IF NOT EXISTS sect_resource_point (
    id BIGINT PRIMARY KEY,
    sect_id BIGINT NOT NULL,
    node_id BIGINT NOT NULL,
    resource_type VARCHAR(32) NOT NULL,
    resource_name VARCHAR(64) NOT NULL,
    risk_level INT NOT NULL DEFAULT 0,
    terrain_type VARCHAR(32) NOT NULL,
    discovered_by_player_id BIGINT NOT NULL,
    discovered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_reported_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    report_count INT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sect_resource_node_name (sect_id, node_id, resource_name),
    INDEX idx_sect_resource_node (sect_id, node_id),
    INDEX idx_sect_resource_list (sect_id, last_reported_at),
    CONSTRAINT fk_sect_resource_point_sect FOREIGN KEY (sect_id) REFERENCES sect(id),
    CONSTRAINT fk_sect_resource_point_player FOREIGN KEY (discovered_by_player_id) REFERENCES player(id)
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
    duration_tier VARCHAR(24) NOT NULL DEFAULT 'BASIC',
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
    node_id BIGINT NOT NULL,
    terrain_type VARCHAR(32) NOT NULL DEFAULT '',
    node_context_json JSON NULL,
    supply_snapshot_json JSON NULL,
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
    INDEX idx_explore_session_node (node_id, status),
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

CREATE TABLE IF NOT EXISTS event_chain_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    region_tag VARCHAR(64) NOT NULL DEFAULT '',
    terrain_tag VARCHAR(32) NOT NULL DEFAULT '',
    route_tags_json JSON NOT NULL,
    min_realm VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    max_steps INT NOT NULL DEFAULT 1,
    trigger_json JSON NOT NULL,
    linked_systems_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_event_chain_trigger (terrain_tag, enabled),
    INDEX idx_event_chain_realm (min_realm, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS event_step_template (
    id BIGINT PRIMARY KEY,
    chain_code VARCHAR(64) NOT NULL,
    step_index INT NOT NULL,
    title VARCHAR(96) NOT NULL,
    content VARCHAR(512) NOT NULL,
    choices_json JSON NOT NULL,
    outcome_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_event_step (chain_code, step_index),
    CONSTRAINT fk_event_step_chain FOREIGN KEY (chain_code) REFERENCES event_chain_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_event_chain (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    node_id BIGINT NOT NULL,
    chain_code VARCHAR(64) NOT NULL,
    current_step INT NOT NULL DEFAULT 1,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    state_json JSON NOT NULL,
    discovered_clues_json JSON NOT NULL,
    expires_at DATETIME NOT NULL,
    completed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_event_chain_active (player_id, status, expires_at),
    INDEX idx_player_event_chain_node (node_id, status),
    CONSTRAINT fk_player_event_chain_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_event_chain_chain FOREIGN KEY (chain_code) REFERENCES event_chain_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO event_chain_template (id, code, name, region_tag, terrain_tag, route_tags_json, min_realm, max_steps, trigger_json, linked_systems_json, enabled)
VALUES
    (9101, 'HERB_FIELD_CLUE', '灵草圃线索', 'RESOURCE', 'forest', JSON_ARRAY('丹修', '采集'), 'QI_REFINING', 3, JSON_OBJECT('specialLocation', 'HERB_FIELD', 'resourceTag', '灵草'), JSON_ARRAY('exploration', 'crafting', 'market'), 1),
    (9102, 'RUINS_SWORD_ECHO_CHAIN', '遗迹剑鸣', 'RUINS', 'ruins', JSON_ARRAY('剑修', '战斗'), 'QI_REFINING', 3, JSON_OBJECT('specialLocation', 'RUINS', 'encounterTag', '遗迹残影'), JSON_ARRAY('exploration', 'battle', 'chronicle'), 1),
    (9103, 'MINE_VEIN_DISPUTE', '矿脉归属', 'RESOURCE', 'mountain', JSON_ARRAY('炼器', '宗门'), 'QI_REFINING', 3, JSON_OBJECT('specialLocation', 'MINE', 'resourceTag', '矿石'), JSON_ARRAY('exploration', 'sect', 'market'), 1),
    (9104, 'WATER_MARKET_RUMOR', '水泽行商', 'MARKET', 'water', JSON_ARRAY('交涉', '坊市'), 'QI_REFINING', 3, JSON_OBJECT('resourceTag', '水系材料'), JSON_ARRAY('exploration', 'market', 'social'), 1),
    (9105, 'WASTELAND_BEAST_HUNT', '荒原兽踪', 'BATTLE', 'wasteland', JSON_ARRAY('体修', '战斗'), 'FOUNDATION', 3, JSON_OBJECT('encounterTag', '荒原凶兽'), JSON_ARRAY('exploration', 'battle', 'sect'), 1),
    (9106, 'SUPPLY_LEDGER_ROUTE', '补给札记', 'MARKET', 'water', JSON_ARRAY('炼丹', '炼器', '制符'), 'QI_REFINING', 3, JSON_OBJECT('specialLocation', 'FERRY', 'resourceTag', '行商线索'), JSON_ARRAY('exploration', 'crafting', 'market', 'sect'), 1),
    (9100, 'ASH_VAULT_CLUE', '灰烬熔窟线索', 'SECRET_REALM', 'wasteland', JSON_ARRAY('筑基', '秘境', '灰骨'), 'FOUNDATION', 3, JSON_OBJECT('specialLocation', 'SECRET_REALM', 'resourceTag', '火系材料'), JSON_ARRAY('exploration', 'secretRealm', 'crafting'), 1),
    (9107, 'CORE_LIGHT_CLUE', '丹光照影线索', 'RUINS', 'ruins', JSON_ARRAY('金丹', '丹光', '秘境'), 'GOLDEN_CORE', 3, JSON_OBJECT('specialLocation', 'RUINS', 'resourceTag', '丹光碎片'), JSON_ARRAY('exploration', 'secretRealm', 'crafting', 'cave'), 1),
    (9108, 'CORE_PATTERN_CORRIDOR', '丹纹回廊', 'RUINS', 'ruins', JSON_ARRAY('金丹', '丹纹', '护符'), 'GOLDEN_CORE', 3, JSON_OBJECT('specialLocation', 'RUINS', 'resourceTag', '丹纹余痕'), JSON_ARRAY('exploration', 'crafting', 'longTask', 'battle'), 1),
    (9109, 'MARKET_PATTERN_LEDGER', '青云墨账', 'MARKET', 'town', JSON_ARRAY('坊市', '丹纹', '交易'), 'QI_REFINING', 3, JSON_OBJECT('specialLocation', 'TOWN', 'resourceTag', '丹纹墨价'), JSON_ARRAY('exploration', 'market', 'crafting', 'achievement'), 1),
    (9122, 'MINE_SWORD_TRIAL_DOSSIER', '矿槽试剑卷宗', 'MARKET', 'town', JSON_ARRAY('筑基', '矿槽', '坊市'), 'FOUNDATION', 2, JSON_OBJECT('specialLocation', 'TOWN', 'resourceTag', '交易'), JSON_ARRAY('exploration', 'market', 'achievement'), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_tag = VALUES(region_tag),
    terrain_tag = VALUES(terrain_tag),
    route_tags_json = VALUES(route_tags_json),
    min_realm = VALUES(min_realm),
    max_steps = VALUES(max_steps),
    trigger_json = VALUES(trigger_json),
    linked_systems_json = VALUES(linked_systems_json),
    enabled = VALUES(enabled);

INSERT INTO event_step_template (id, chain_code, step_index, title, content, choices_json, outcome_json)
VALUES
    (9201, 'HERB_FIELD_CLUE', 1, '辨认草脉', '灵草圃边缘有新鲜折痕，像是有人刚采走一批嫩芽。', JSON_ARRAY(
        JSON_OBJECT('code', 'TRACE_SCENT', 'label', '循着草木清气追踪', 'risk', 8, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'MARK_FIELD', 'label', '标记可采集位置', 'risk', 3, 'effect', 'RESOURCE')
    ), JSON_OBJECT('clue', '草木清气指向更深处', 'linked', JSON_ARRAY('crafting', 'market'))),
    (9202, 'HERB_FIELD_CLUE', 2, '采集分流', '你找到了灵草生长更旺的支脉，可选择稳妥采集或记录行情。', JSON_ARRAY(
        JSON_OBJECT('code', 'GATHER_BATCH', 'label', '采一批可用灵草', 'risk', 12, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 40, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)))),
        JSON_OBJECT('code', 'PRICE_NOTE', 'label', '记录坊市行情线索', 'risk', 0, 'effect', 'CLUE', 'reward', JSON_OBJECT('spiritStone', 12))
    ), JSON_OBJECT('clue', '灵草行情线索已记录', 'linked', JSON_ARRAY('market'))),
    (9205, 'HERB_FIELD_CLUE', 3, '归档草价', '你将灵草产地、品质和坊市需求整理成一份可流通的行情札记。', JSON_ARRAY(
        JSON_OBJECT('code', 'MARKET_NOTE', 'label', '带着行情札记回坊市', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('spiritStone', 18)),
        JSON_OBJECT('code', 'CRAFTING_SAMPLE', 'label', '留样供炼丹试验', 'risk', 6, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
    ), JSON_OBJECT('clue', '灵草产地和行情已归档', 'linked', JSON_ARRAY('crafting', 'market'))),
    (9203, 'RUINS_SWORD_ECHO_CHAIN', 1, '回廊剑音', '断壁间传来细碎剑鸣，越靠近越能感到锋锐残意。', JSON_ARRAY(
        JSON_OBJECT('code', 'LISTEN_EDGE', 'label', '辨认剑鸣节奏', 'risk', 10, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'DRAW_WEAPON', 'label', '拔剑试探残影', 'risk', 18, 'effect', 'BATTLE')
    ), JSON_OBJECT('clue', '剑鸣来自坍塌殿廊之后', 'linked', JSON_ARRAY('battle', 'chronicle'))),
    (9204, 'RUINS_SWORD_ECHO_CHAIN', 2, '残影露锋', '一缕剑影贴着断碑浮现，像是在等待真正的对手。', JSON_ARRAY(
        JSON_OBJECT('code', 'CHALLENGE_SHADE', 'label', '挑战遗迹剑影', 'risk', 28, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'RUBBING_MARK', 'label', '拓印剑痕后撤', 'risk', 8, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '遗迹剑痕已拓印', 'linked', JSON_ARRAY('battle', 'chronicle'))),
    (9206, 'RUINS_SWORD_ECHO_CHAIN', 3, '剑影邀战', '拓印完成后，断碑后的残影彻底凝实，向你递出最后一剑。', JSON_ARRAY(
        JSON_OBJECT('code', 'BATTLE_READY', 'label', '回世界处理敌踪', 'risk', 28, 'effect', 'BATTLE', 'routeTarget', '/world?intent=ENCOUNTER'),
        JSON_OBJECT('code', 'KEEP_FRAGMENT', 'label', '收好剑痕残片离开', 'risk', 5, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 90, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '遗迹残影已显形', 'linked', JSON_ARRAY('battle', 'chronicle'))),
    (9207, 'MINE_VEIN_DISPUTE', 1, '辨认矿脉', '山壁裂隙里有灵矿微光，但旁边也留着别宗修士的旧标记。', JSON_ARRAY(
        JSON_OBJECT('code', 'TRACE_VEIN', 'label', '沿矿脉走势勘探', 'risk', 10, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'REPORT_SECT', 'label', '先回宗门备案', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect')
    ), JSON_OBJECT('clue', '矿脉支线通向山腹', 'linked', JSON_ARRAY('sect', 'market'))),
    (9208, 'MINE_VEIN_DISPUTE', 2, '山腹界碑', '半埋的界碑记录着旧日采矿权，擦去尘土后仍能看到灵纹。', JSON_ARRAY(
        JSON_OBJECT('code', 'COPY_STELE', 'label', '拓印界碑纹路', 'risk', 6, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 55)),
        JSON_OBJECT('code', 'GATHER_ORE', 'label', '采下一袋矿石样本', 'risk', 18, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 65, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SMALL_SPIRIT_STONE_POUCH', 'quantity', 1))))
    ), JSON_OBJECT('clue', '界碑纹路可作为宗门资源凭据', 'linked', JSON_ARRAY('sect'))),
    (9209, 'MINE_VEIN_DISPUTE', 3, '归宗定脉', '矿石样本和界碑拓片足以提交宗门，也能带去坊市试探行情。', JSON_ARRAY(
        JSON_OBJECT('code', 'SECT_RESOURCE', 'label', '提交宗门资源点', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect', 'reward', JSON_OBJECT('spiritStone', 20)),
        JSON_OBJECT('code', 'MARKET_ORE', 'label', '查看矿石行情', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('spiritStone', 24))
    ), JSON_OBJECT('clue', '矿脉归属和行情已记录', 'linked', JSON_ARRAY('sect', 'market'))),
    (9210, 'WATER_MARKET_RUMOR', 1, '渡口传价', '水泽边的行商正在压价收购灵贝，言语间提到坊市有人高价求水系材料。', JSON_ARRAY(
        JSON_OBJECT('code', 'ASK_PRICE', 'label', '打听真实收购价', 'risk', 4, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'GATHER_SHELL', 'label', '先采一批灵贝', 'risk', 12, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 10))
    ), JSON_OBJECT('clue', '水系材料在坊市有短期需求', 'linked', JSON_ARRAY('market', 'social'))),
    (9211, 'WATER_MARKET_RUMOR', 2, '压价试探', '行商愿意透露买家线索，但要求你证明这批材料确有灵性。', JSON_ARRAY(
        JSON_OBJECT('code', 'SHOW_SAMPLE', 'label', '展示灵贝样本', 'risk', 5, 'effect', 'MARKET', 'routeTarget', '/market'),
        JSON_OBJECT('code', 'SHARE_RUMOR', 'label', '整理成宗门情报', 'risk', 0, 'effect', 'CLUE', 'routeTarget', '/social')
    ), JSON_OBJECT('clue', '买家偏好新鲜水系材料', 'linked', JSON_ARRAY('market', 'social'))),
    (9212, 'WATER_MARKET_RUMOR', 3, '行情成卡', '你把渡口价格、买家偏好和采集地点整理成一张可分享的行情卡。', JSON_ARRAY(
        JSON_OBJECT('code', 'GO_MARKET', 'label', '前往坊市看行情', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('spiritStone', 18)),
        JSON_OBJECT('code', 'GO_SOCIAL', 'label', '分享到社交频道', 'risk', 0, 'effect', 'CLUE', 'routeTarget', '/social', 'reward', JSON_OBJECT('exp', 50))
    ), JSON_OBJECT('clue', '水泽行情卡已生成', 'linked', JSON_ARRAY('market', 'social'))),
    (9213, 'WASTELAND_BEAST_HUNT', 1, '骨沙足印', '炎荒地的骨沙被踩出深坑，足印里还残留着灼热灵息。', JSON_ARRAY(
        JSON_OBJECT('code', 'TRACK_BEAST', 'label', '追踪荒原凶兽', 'risk', 18, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'SET_MARKER', 'label', '标记危险地带', 'risk', 4, 'effect', 'SECT', 'routeTarget', '/sect')
    ), JSON_OBJECT('clue', '凶兽向干涸河床移动', 'linked', JSON_ARRAY('battle', 'sect'))),
    (9214, 'WASTELAND_BEAST_HUNT', 2, '干涸河床', '河床裂隙中散着兽骨和焦痕，适合布置简易伏击。', JSON_ARRAY(
        JSON_OBJECT('code', 'SET_AMBUSH', 'label', '布置伏击点', 'risk', 12, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 55)),
        JSON_OBJECT('code', 'RETREAT_REPORT', 'label', '回宗门请求清剿', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect')
    ), JSON_OBJECT('clue', '伏击点已就绪', 'linked', JSON_ARRAY('battle', 'sect'))),
    (9215, 'WASTELAND_BEAST_HUNT', 3, '兽影入伏', '荒原凶兽踏入伏击圈，若准备不足也可以先把清剿线索交给宗门。', JSON_ARRAY(
        JSON_OBJECT('code', 'BATTLE_BEAST', 'label', '回世界处理敌踪', 'risk', 28, 'effect', 'BATTLE', 'routeTarget', '/world?intent=ENCOUNTER'),
        JSON_OBJECT('code', 'SECT_HUNT', 'label', '发布宗门清剿线索', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect', 'reward', JSON_OBJECT('spiritStone', 16))
    ), JSON_OBJECT('clue', '荒原清剿线索已成形', 'linked', JSON_ARRAY('battle', 'sect')))
    ,
    (9219, 'ASH_VAULT_CLUE', 1, '灰纹入口', '炎荒地的秘境裂口边缘有灰纹浮动，像是通向更深的熔窟。', JSON_ARRAY(
        JSON_OBJECT('code', 'READ_ASH_GRAIN', 'label', '辨认灰纹走向', 'risk', 10, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'COLLECT_WARM_DUST', 'label', '收取温热灰粉', 'risk', 16, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 85, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))))
    ), JSON_OBJECT('clue', '灰纹指向炎荒秘境深处', 'linked', JSON_ARRAY('secretRealm', 'crafting'))),
    (9220, 'ASH_VAULT_CLUE', 2, '残炉听息', '裂口下方传来缓慢炉息，焦骨板在热流里发出细响。', JSON_ARRAY(
        JSON_OBJECT('code', 'STABILIZE_BREATH', 'label', '稳住炉息节奏', 'risk', 18, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 100, 'spiritStone', 24)),
        JSON_OBJECT('code', 'PRY_BONE_PLATE', 'label', '撬取焦骨板', 'risk', 28, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))))
    ), JSON_OBJECT('clue', '残炉仍能开启一段熔窟通路', 'linked', JSON_ARRAY('secretRealm'))),
    (9221, 'ASH_VAULT_CLUE', 3, '熔窟开隙', '灰纹和炉息终于对齐，秘境裂口短暂稳定，可以进入灰烬熔窟。', JSON_ARRAY(
        JSON_OBJECT('code', 'ENTER_ASH_VAULT', 'label', '回世界深入核心', 'risk', 0, 'effect', 'SECRET_REALM', 'routeTarget', '/world?intent=SECRET_REALM', 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 30)),
        JSON_OBJECT('code', 'MARK_VAULT_ROUTE', 'label', '标记熔窟路线', 'risk', 4, 'effect', 'CLUE', 'routeTarget', '/world', 'reward', JSON_OBJECT('exp', 90, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1))))
    ), JSON_OBJECT('clue', '灰烬熔窟入口已稳定', 'linked', JSON_ARRAY('secretRealm', 'world')))
    ,
    (9216, 'SUPPLY_LEDGER_ROUTE', 1, '渡口听价', '清溪渡口的跑船人正在交换材料价目，你可以先记下最近最缺的补给。', JSON_ARRAY(
        JSON_OBJECT('code', 'LIST_PRICE', 'label', '记录补给价格', 'risk', 4, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'ASK_NEED', 'label', '问清当前最缺什么', 'risk', 2, 'effect', 'CLUE')
    ), JSON_OBJECT('clue', '温玉露和水灵贝在坊市都很抢手', 'linked', JSON_ARRAY('crafting', 'market'))),
    (9217, 'SUPPLY_LEDGER_ROUTE', 2, '匠铺试样', '你把两种常见配方原料交给坊市匠铺试作，换来的反馈决定后续该偏丹修还是炼器。', JSON_ARRAY(
        JSON_OBJECT('code', 'SHOW_DEW', 'label', '递上温玉露样本', 'risk', 6, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 55, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1)))),
        JSON_OBJECT('code', 'SHOW_SAND', 'label', '递上脉纹石砂样本', 'risk', 8, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))))
    ), JSON_OBJECT('clue', '匠铺愿意收购补给原料', 'linked', JSON_ARRAY('crafting', 'sect'))),
    (9218, 'SUPPLY_LEDGER_ROUTE', 3, '补给札记', '样本与价目都整理完毕，接下来可将补给札记带去宗门或坊市换取长期收益。', JSON_ARRAY(
        JSON_OBJECT('code', 'GO_SECT', 'label', '交给宗门记档', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect', 'reward', JSON_OBJECT('spiritStone', 22)),
        JSON_OBJECT('code', 'GO_MARKET', 'label', '带回坊市出售', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 18))
    ), JSON_OBJECT('clue', '补给札记已成册', 'linked', JSON_ARRAY('market', 'sect'))),
    (9222, 'CORE_LIGHT_CLUE', 1, '丹纹初照', '照影台外侧的断碑浮出一圈金色丹纹，纹路随呼吸明暗起伏。', JSON_ARRAY(
        JSON_OBJECT('code', 'READ_CORE_PATTERN', 'label', '辨认丹纹起伏', 'risk', 12, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'COLLECT_LIGHT_DUST', 'label', '收拢细碎金尘', 'risk', 22, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
    ), JSON_OBJECT('clue', '丹纹指向照影台内侧的试压石阶', 'linked', JSON_ARRAY('secretRealm', 'crafting'))),
    (9223, 'CORE_LIGHT_CLUE', 2, '试压石阶', '石阶上的金影压痕会随着金丹灵压变化，稍有急躁就会反震经脉。', JSON_ARRAY(
        JSON_OBJECT('code', 'STEADY_CORE_LIGHT', 'label', '稳住金丹灵压', 'risk', 18, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 34)),
        JSON_OBJECT('code', 'PRY_LIGHT_FRAGMENT', 'label', '撬取丹光碎片', 'risk', 34, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '试压石阶能稳定照影台入口', 'linked', JSON_ARRAY('secretRealm', 'cave'))),
    (9224, 'CORE_LIGHT_CLUE', 3, '照影台门', '丹纹和石阶压痕逐渐对齐，照影台内侧短暂敞开一线金光。', JSON_ARRAY(
        JSON_OBJECT('code', 'ENTER_CORE_LIGHT_DAIS', 'label', '回世界深入核心', 'risk', 0, 'effect', 'SECRET_REALM', 'routeTarget', '/world?intent=SECRET_REALM', 'reward', JSON_OBJECT('exp', 180, 'spiritStone', 42)),
        JSON_OBJECT('code', 'MARK_TEMPER_ROUTE', 'label', '标记温养路线', 'risk', 6, 'effect', 'CLUE', 'routeTarget', '/cave', 'reward', JSON_OBJECT('exp', 150, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '金丹照影台入口已可短暂稳定', 'linked', JSON_ARRAY('secretRealm', 'cave'))),
    (9225, 'CORE_PATTERN_CORRIDOR', 1, '余纹回响', '守影定纹后的护符在照影台外侧轻轻发热，断碑裂缝里残留的丹纹开始彼此应和。', JSON_ARRAY(
        JSON_OBJECT('code', 'ALIGN_TALISMAN_PATTERN', 'label', '以护符对齐余纹', 'risk', 14, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 32)),
        JSON_OBJECT('code', 'COLLECT_PATTERN_INK', 'label', '收取纹路墨息', 'risk', 24, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 165, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
    ), JSON_OBJECT('clue', '护符能压住回廊外侧的丹纹回潮', 'linked', JSON_ARRAY('crafting', 'longTask'))),
    (9226, 'CORE_PATTERN_CORRIDOR', 2, '护纹石龛', '回廊石龛里嵌着一枚暗淡金点，只有把护符纹路压稳后，丹光碎片才不会被震散。', JSON_ARRAY(
        JSON_OBJECT('code', 'STEADY_WARD_SIGIL', 'label', '稳住护纹石龛', 'risk', 20, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 175, 'spiritStone', 38)),
        JSON_OBJECT('code', 'PRY_CORE_LIGHT_DUST', 'label', '撬取丹光残片', 'risk', 36, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 215, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '石龛后的丹纹指向更深处的守影残台', 'linked', JSON_ARRAY('battle', 'crafting'))),
    (9227, 'CORE_PATTERN_CORRIDOR', 3, '残台定影', '回廊尽头的残台还留着丹纹守影散去后的淡影，可以选择继续温养护符，或把路线标记给后续派遣。', JSON_ARRAY(
        JSON_OBJECT('code', 'MARK_WARDING_ROUTE', 'label', '标记定纹派遣路线', 'risk', 4, 'effect', 'CLUE', 'routeTarget', '/long-tasks', 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
        JSON_OBJECT('code', 'TEMPER_PATTERN_TALISMAN', 'label', '温养丹纹护符', 'risk', 18, 'effect', 'REWARD', 'routeTarget', '/professions', 'reward', JSON_OBJECT('exp', 230, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1))))
    ), JSON_OBJECT('clue', '丹纹回廊已被重新标记，可反复支撑护符与派遣路线', 'linked', JSON_ARRAY('longTask', 'crafting'))),
    (9228, 'MARKET_PATTERN_LEDGER', 1, '墨铺听账', '青云坊墨铺门口挂着新改的窄木牌，清溪咸灵墨和照影丹纹残拓被列在同一栏。', JSON_ARRAY(
        JSON_OBJECT('code', 'COPY_INK_PRICE', 'label', '抄下潮墨价目', 'risk', 0, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 70, 'spiritStone', 12)),
        JSON_OBJECT('code', 'ASK_PATTERN_DEMAND', 'label', '询问丹纹缺口', 'risk', 0, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 80))
    ), JSON_OBJECT('clue', '青云坊墨铺正在收集丹纹潮墨行情', 'linked', JSON_ARRAY('market', 'crafting'))),
    (9229, 'MARKET_PATTERN_LEDGER', 2, '残拓核验', '墨铺掌柜递来一张照影台外围的残拓，要求把墨色、纹路和清溪潮气逐项对照。', JSON_ARRAY(
        JSON_OBJECT('code', 'VERIFY_RUBBING', 'label', '核验丹纹残拓', 'risk', 4, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 90, 'spiritStone', 18)),
        JSON_OBJECT('code', 'SET_ASIDE_INK_SAMPLE', 'label', '留下一份墨样', 'risk', 6, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 95, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
    ), JSON_OBJECT('clue', '残拓确认了丹纹潮墨可用于护符复描', 'linked', JSON_ARRAY('crafting', 'achievement'))),
    (9230, 'MARKET_PATTERN_LEDGER', 3, '墨账交割', '价目、残拓和墨样已经对齐，墨铺愿把这份墨账记入青云坊小册，供后续修士照价取材。', JSON_ARRAY(
        JSON_OBJECT('code', 'FILE_PATTERN_LEDGER', 'label', '归档丹纹墨账', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('exp', 115, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
        JSON_OBJECT('code', 'SEND_TO_TALISMAN_STALL', 'label', '送去符摊试墨', 'risk', 4, 'effect', 'REWARD', 'routeTarget', '/professions', 'reward', JSON_OBJECT('exp', 125, 'spiritStone', 16))
    ), JSON_OBJECT('clue', '青云坊丹纹墨账已归档，可支撑后续换墨与制符', 'linked', JSON_ARRAY('market', 'crafting'))),
    (9231, 'MINE_SWORD_TRIAL_DOSSIER', 1, '卷宗核价', '青云坊器摊拿到宗门复核后的试剑记录，正在对照黑铁矿气、遗迹剑片和温锋剑回炉损耗。', JSON_ARRAY(
        JSON_OBJECT('code', 'COMPARE_ORE_LEDGER', 'label', '核对黑铁矿账', 'risk', 0, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 95, 'spiritStone', 20)),
        JSON_OBJECT('code', 'SET_ASIDE_FRAGMENT_NOTE', 'label', '留下剑片残注', 'risk', 4, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '试剑回炉记录已和坊市矿价对上', 'linked', JSON_ARRAY('market', 'achievement'))),
    (9232, 'MINE_SWORD_TRIAL_DOSSIER', 2, '试剑成卷', '器摊把宗门复核、矿槽残影和回炉耗材抄成一份薄卷，后续修士可以按卷宗补齐温锋剑材料。', JSON_ARRAY(
        JSON_OBJECT('code', 'FILE_TRIAL_DOSSIER', 'label', '归档试剑卷宗', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('exp', 125, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
        JSON_OBJECT('code', 'SEND_COPY_TO_SECT', 'label', '送回宗门备份', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect', 'reward', JSON_OBJECT('exp', 115, 'spiritStone', 24))
    ), JSON_OBJECT('clue', '矿槽试剑卷宗已归档，可支撑后续材料补给', 'linked', JSON_ARRAY('market', 'sect')))
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    content = VALUES(content),
    choices_json = VALUES(choices_json),
    outcome_json = VALUES(outcome_json);

CREATE TABLE IF NOT EXISTS secret_realm_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    min_realm VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    entrance_rule_json JSON NOT NULL,
    entry_cost_json JSON NOT NULL,
    step_count INT NOT NULL DEFAULT 3,
    drop_table_json JSON NOT NULL,
    first_clear_reward_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_secret_realm_enabled (enabled, min_realm)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_secret_run (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    realm_code VARCHAR(64) NOT NULL,
    node_id BIGINT NOT NULL,
    current_step INT NOT NULL DEFAULT 0,
    pending_step INT NULL,
    battle_room_id VARCHAR(64) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    rewards_json JSON NOT NULL,
    expires_at DATETIME NOT NULL,
    completed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_secret_run_active (player_id, status, expires_at),
    INDEX idx_player_secret_run_realm (player_id, realm_code, status),
    INDEX idx_player_secret_run_node (node_id, status),
    INDEX idx_player_secret_run_battle (battle_room_id, status),
    CONSTRAINT fk_secret_run_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_secret_run_template FOREIGN KEY (realm_code) REFERENCES secret_realm_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_rule_json, entry_cost_json, step_count, drop_table_json, first_clear_reward_json, enabled)
VALUES
    (9301, 'HERB_GARDEN_REALM', '灵圃小境', 'QI_REFINING', JSON_OBJECT('specialLocation', 'HERB_FIELD', 'terrain', 'forest'), JSON_OBJECT('spiritStone', 12), 3, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '辨草入径', 'reward', JSON_OBJECT('exp', 35, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)))),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '灵露分流', 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 8)),
        JSON_OBJECT('step', 3, 'type', 'BOSS', 'title', '药圃灵傀', 'reward', JSON_OBJECT('exp', 80, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1))))
    ), JSON_OBJECT('exp', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))), 1),
    (9302, 'RUIN_SWORD_REALM', '断碑剑境', 'QI_REFINING', JSON_OBJECT('specialLocation', 'RUINS', 'terrain', 'ruins'), JSON_OBJECT('spiritStone', 25), 3, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'EVENT', 'title', '听碑辨锋', 'reward', JSON_OBJECT('exp', 55)),
        JSON_OBJECT('step', 2, 'type', 'BATTLE', 'title', '残影试剑', 'reward', JSON_OBJECT('exp', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BOSS', 'title', '断碑剑痕', 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 35))
    ), JSON_OBJECT('exp', 150, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 1),
    (9303, 'MINE_HEART_REALM', '灵矿心窟', 'QI_REFINING', JSON_OBJECT('specialLocation', 'MINE', 'terrain', 'mountain'), JSON_OBJECT('spiritStone', 20), 3, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '听矿辨脉', 'reward', JSON_OBJECT('exp', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '避开塌方', 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 18)),
        JSON_OBJECT('step', 3, 'type', 'BOSS', 'title', '矿心灵傀', 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2))))
    ), JSON_OBJECT('exp', 150, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_AXE', 'quantity', 1))), 1),
    (9304, 'QINGXI_WATER_REALM', '清溪水府', 'QI_REFINING', JSON_OBJECT('terrain', 'water'), JSON_OBJECT('spiritStone', 16), 3, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '听潮入府', 'reward', JSON_OBJECT('exp', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)))),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '避开暗流', 'reward', JSON_OBJECT('exp', 58, 'spiritStone', 14)),
        JSON_OBJECT('step', 3, 'type', 'BOSS', 'title', '礁壳水影', 'reward', JSON_OBJECT('exp', 92, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2))))
    ), JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STREAM_CLOUD_BOOTS', 'quantity', 1))), 1),
    (9305, 'FLAME_BONE_CRYPT', '炎骨窟', 'FOUNDATION', JSON_OBJECT('terrain', 'wasteland'), JSON_OBJECT('spiritStone', 36), 4, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'TRAP', 'title', '踏入热砂', 'reward', JSON_OBJECT('exp', 70, 'spiritStone', 18)),
        JSON_OBJECT('step', 2, 'type', 'GATHER', 'title', '拾取温骨', 'reward', JSON_OBJECT('exp', 82, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '骨火回潮', 'reward', JSON_OBJECT('exp', 96, 'spiritStone', 26)),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '炎骨兽影', 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 2))))
    ), JSON_OBJECT('exp', 220, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_realm = VALUES(min_realm),
    entrance_rule_json = VALUES(entrance_rule_json),
    entry_cost_json = VALUES(entry_cost_json),
    step_count = VALUES(step_count),
    drop_table_json = VALUES(drop_table_json),
    first_clear_reward_json = VALUES(first_clear_reward_json),
    enabled = VALUES(enabled);

CREATE TABLE IF NOT EXISTS player_intel (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    intel_type VARCHAR(32) NOT NULL,
    source_type VARCHAR(48) NOT NULL,
    source_id VARCHAR(96) NOT NULL DEFAULT '',
    title VARCHAR(128) NOT NULL,
    content_json JSON NOT NULL,
    visibility VARCHAR(24) NOT NULL DEFAULT 'PRIVATE',
    route_target VARCHAR(255) NOT NULL DEFAULT '',
    expires_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_intel_source (player_id, source_type, source_id, intel_type),
    INDEX idx_player_intel_list (player_id, visibility, expires_at, created_at),
    CONSTRAINT fk_player_intel_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_position (
    player_id BIGINT PRIMARY KEY,
    current_node_id BIGINT NOT NULL,
    destination_node_id BIGINT NULL,
    travel_started_at DATETIME NULL,
    travel_arrive_at DATETIME NULL,
    last_moved_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_position_node (current_node_id),
    INDEX idx_player_position_destination_node (destination_node_id),
    CONSTRAINT fk_player_position_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS map_node (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    region_id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    node_type VARCHAR(32) NOT NULL,
    parent_code VARCHAR(64) NOT NULL DEFAULT '',
    continent_name VARCHAR(64) NOT NULL,
    zone_name VARCHAR(64) NOT NULL,
    danger_level INT NOT NULL DEFAULT 0,
    spirit_density INT NOT NULL DEFAULT 0,
    resource_tags_json JSON NOT NULL,
    encounter_tags_json JSON NOT NULL,
    unlock_rule_json JSON NOT NULL,
    description VARCHAR(255) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_map_node_region (region_id, enabled),
    INDEX idx_map_node_zone (continent_name, zone_name, enabled),
    CONSTRAINT fk_map_node_region FOREIGN KEY (region_id) REFERENCES map_region(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS map_node_item_drop (
    id BIGINT PRIMARY KEY,
    map_node_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    drop_type VARCHAR(32) NOT NULL DEFAULT 'GATHER',
    quantity_min INT NOT NULL DEFAULT 1,
    quantity_max INT NOT NULL DEFAULT 1,
    weight INT NOT NULL DEFAULT 100,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_map_node_item_drop (map_node_id, item_template_id, drop_type),
    INDEX idx_map_node_item_drop_item (item_template_id, enabled),
    CONSTRAINT fk_map_node_item_drop_node FOREIGN KEY (map_node_id) REFERENCES map_node(id),
    CONSTRAINT fk_map_node_item_drop_item FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS map_route (
    id BIGINT PRIMARY KEY,
    from_node_id BIGINT NOT NULL,
    to_node_id BIGINT NOT NULL,
    route_type VARCHAR(32) NOT NULL DEFAULT 'FLYING',
    travel_seconds INT NOT NULL DEFAULT 0,
    spirit_stone_cost INT NOT NULL DEFAULT 0,
    min_realm VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    unlock_rule_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_map_route_pair (from_node_id, to_node_id),
    INDEX idx_map_route_to_node (to_node_id, enabled),
    CONSTRAINT fk_map_route_from_node FOREIGN KEY (from_node_id) REFERENCES map_node(id),
    CONSTRAINT fk_map_route_to_node FOREIGN KEY (to_node_id) REFERENCES map_node(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_node_discovery (
    player_id BIGINT NOT NULL,
    node_id BIGINT NOT NULL,
    discovery_level VARCHAR(24) NOT NULL DEFAULT 'DISCOVERED',
    explore_depth INT NOT NULL DEFAULT 0,
    unlock_source VARCHAR(64) NOT NULL DEFAULT 'SYSTEM',
    discovered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_visited_at DATETIME NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (player_id, node_id),
    INDEX idx_player_node_discovery_node (node_id, discovery_level),
    CONSTRAINT fk_player_node_discovery_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_node_discovery_node FOREIGN KEY (node_id) REFERENCES map_node(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_node_delve (
    id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    node_id BIGINT NOT NULL,
    current_depth INT NOT NULL DEFAULT 0,
    max_depth INT NOT NULL DEFAULT 3,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    risk_percent INT NOT NULL DEFAULT 0,
    yield_percent INT NOT NULL DEFAULT 100,
    pending_haul_json TEXT NULL,
    state_json TEXT NULL,
    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    expires_at DATETIME NULL,
    PRIMARY KEY (id),
    INDEX idx_player_node_delve_player (player_id, status),
    INDEX idx_player_node_delve_node (node_id),
    CONSTRAINT fk_player_node_delve_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_node_delve_node FOREIGN KEY (node_id) REFERENCES map_node(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order)
VALUES
    (1001, 'EASTERN_WILDERNESS', NULL, '东荒', 'CONTINENT', 'CONTINENT', 'QI_REFINING', 1.00, 1, '新入道者最常活动的大洲，宗门、坊市和外围险地交错。', 10),
    (2001, 'OUTER_SECT_HILL', 1001, '青云平原', 'ZONE', 'SAFE', 'QI_REFINING', 1.00, 1, '青云宗外缘平原，外门弟子、散修坊市和基础修行线索集中于此。', 20),
    (2002, 'SPIRIT_FIELD', 1001, '百草灵田', 'ZONE', 'RESOURCE', 'QI_REFINING', 1.20, 2, '宗门灵田，偶有低阶妖兽骚扰。', 30),
    (2003, 'MIST_FOREST', 1001, '迷雾林', 'ZONE', 'WILD', 'QI_REFINING', 1.45, 4, '雾气常年不散，适合采药，也容易遭遇妖兽。', 40),
    (2004, 'CAVE_ABODE', 1001, '临时洞府', 'ZONE', 'CULTIVATION', 'FOUNDATION', 1.85, 3, '筑基修士租用的静修洞府。', 50),
    (2005, 'ANCIENT_RUINS', 1001, '落日山脉', 'ZONE', 'DUNGEON', 'FOUNDATION', 2.20, 7, '断碑遗迹所在山脉，危险与机缘并存。', 60),
    (2006, 'QINGXI_FERRY', 1001, '清溪渡口', 'ZONE', 'MARKET', 'QI_REFINING', 1.28, 3, '坊市水路的低阶集散地，灵贝、药草和护送委托都从这里转运。', 45),
    (2007, 'BLACKSTONE_MINE', 1001, '黑石矿脉', 'ZONE', 'RESOURCE', 'QI_REFINING', 1.55, 5, '外门弟子能接触到的第一处矿脉，矿气厚重，也常有守矿妖物出没。', 55),
    (2008, 'FLAME_WASTE_EDGE', 1001, '炎荒外缘', 'ZONE', 'WILD', 'FOUNDATION', 1.78, 6, '落日山脉外围的灼热荒地，适合筑基修士寻找火骨与清剿线索。', 65)
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    name = VALUES(name),
    hierarchy_type = VALUES(hierarchy_type),
    region_type = VALUES(region_type),
    min_realm = VALUES(min_realm),
    cultivation_rate = VALUES(cultivation_rate),
    risk_level = VALUES(risk_level),
    description = VALUES(description),
    sort_order = VALUES(sort_order);

INSERT INTO map_node (id, code, region_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, resource_tags_json, encounter_tags_json, unlock_rule_json, description, sort_order, enabled)
VALUES
    (15001, 'QINGYUN_MARKET', 2001, '青云坊', 'MARKET', '', '东荒', '青云平原', 1, 45, JSON_ARRAY('交易', '丹纹墨价', '行商线索'), JSON_ARRAY(), JSON_OBJECT('default', true), '东荒外围最稳定的散修坊市，适合买卖补给、核对丹纹墨价、打听地志和接触委托。', 10, 1),
    (15002, 'OUTER_SECT_HILL_NODE', 2001, '外门山坡', 'FIELD', '', '东荒', '青云平原', 1, 52, JSON_ARRAY('杂项材料'), JSON_ARRAY(), JSON_OBJECT('default', true), '新入道者常驻足的山坡，残留旧剑痕和基础修行线索。', 20, 1),
    (15003, 'SPIRIT_FIELD_NODE', 2002, '百草灵田', 'HERB_FIELD', '', '东荒', '青云平原', 2, 72, JSON_ARRAY('灵草', '木系材料'), JSON_ARRAY('灵田守卫'), JSON_OBJECT('default', true), '灵气温和的药田，凝露草、药性情报和宗门资源点都从这里展开。', 30, 1),
    (15004, 'MIST_FOREST_NODE', 2003, '迷雾林', 'FOREST', '', '东荒', '落日山脉', 4, 64, JSON_ARRAY('灵草', '妖兽材料'), JSON_ARRAY('山林妖兽'), JSON_OBJECT('default', true), '雾气遮蔽神识的林地，适合追踪、采药和验证探索补给。', 40, 1),
    (15005, 'ANCIENT_RUINS_NODE', 2005, '断碑遗迹', 'RUINS', '', '东荒', '落日山脉', 5, 58, JSON_ARRAY('遗迹残片'), JSON_ARRAY('遗迹剑影'), JSON_OBJECT('intelRequired', false), '残碑下仍有剑鸣回荡，事件链、秘境入口和战斗试炼会在这里交汇。', 50, 1),
    (15006, 'CAVE_ABODE_NODE', 2004, '临时洞府', 'CAVE', '', '东荒', '青云平原', 0, 60, JSON_ARRAY('洞府灵机'), JSON_ARRAY(), JSON_OBJECT('default', true), '可用于闭关、设施整备和派遣回收的临时洞府。', 60, 1),
    (15007, 'QINGXI_FERRY_NODE', 2006, '清溪渡口', 'FERRY', '', '东荒', '清溪水路', 3, 62, JSON_ARRAY('水灵贝', '水系材料', '行商线索'), JSON_ARRAY('水泽精怪'), JSON_OBJECT('default', true), '青云坊通往水泽的渡口，行情、护送和水系材料会在这里汇合。', 45, 1),
    (15008, 'BLACKSTONE_MINE_NODE', 2007, '黑石矿脉', 'MINE', '', '东荒', '落日山脉', 5, 74, JSON_ARRAY('黑铁矿', '炼器材料'), JSON_ARRAY('矿脉守卫'), JSON_OBJECT('default', true), '低阶炼器材料的主要产地，矿卫、塌方和宗门资源点围绕此处展开。', 55, 1),
    (15009, 'FLAME_WASTE_EDGE_NODE', 2008, '炎荒外缘', 'WASTELAND', '', '东荒', '落日山脉', 6, 66, JSON_ARRAY('炎骨片', '火系材料'), JSON_ARRAY('荒原凶兽', '精英敌人'), JSON_OBJECT('minRealm', 'FOUNDATION'), '筑基修士开始接触的灼热荒地，火骨、清剿和高风险探索在这里递进。', 65, 1),
    (15010, 'CORE_LIGHT_DAIS_NODE', 2005, '金丹照影台', 'RUINS', 'ANCIENT_RUINS_NODE', '东荒', '落日山脉', 8, 82, JSON_ARRAY('丹光碎片', '金丹材料', '遗迹剑意', '丹纹余痕'), JSON_ARRAY('丹光照影', '金影试压', '丹纹守影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE', 'realmStage', 'earlyCore'), '断碑遗迹深处的金丹照影台，金丹初成者可在此收拢丹光、试压灵威，并把丹光碎片带回炼丹与炼器。', 70, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_id = VALUES(region_id),
    node_type = VALUES(node_type),
    parent_code = VALUES(parent_code),
    continent_name = VALUES(continent_name),
    zone_name = VALUES(zone_name),
    danger_level = VALUES(danger_level),
    spirit_density = VALUES(spirit_density),
    resource_tags_json = VALUES(resource_tags_json),
    encounter_tags_json = VALUES(encounter_tags_json),
    unlock_rule_json = VALUES(unlock_rule_json),
    description = VALUES(description),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'SPIRIT_HERB'
WHERE mn.code IN (
    'OUTER_SECT_HILL_NODE', 'MIST_FOREST_NODE', 'CAVE_ABODE_NODE', 'BLUE_REED_SHOAL_NODE', 'MERFOLK_OUTER_PORT_NODE', 'PEARL_LEDGER_HALL_NODE',
    'SNOWPINE_GATE_NODE', 'FROST_MOSS_VALLEY_NODE', 'MIRROR_ICE_LAKE_NODE', 'AURORA_COLD_POOL_NODE', 'BEIMING_COLD_MARKET_NODE',
    'RED_SKY_ASH_PORT_NODE', 'LAVA_BONE_FIELD_NODE', 'THUNDER_EDGE_STEPPE_NODE', 'THUNDER_TRIAL_ALTAR_NODE', 'SKY_ANVIL_TERRACE_NODE',
    'STAR_SAND_OUTPOST_NODE', 'SILVER_SAND_BELT_NODE', 'STAR_WHALE_GRAVE_NODE', 'FALLEN_MAST_RUINS_NODE', 'ANCIENT_STAR_DOCK_NODE',
    'SKY_VEIL_GATE_MARKET_NODE', 'BROKEN_STAR_GATE_NODE', 'VOID_TIDE_OBSERVATORY_NODE', 'SOUL_LAMP_WHARF_NODE', 'ASH_REED_MARSH_NODE',
    'NETHER_RIVER_SHOAL_NODE', 'YELLOW_SPRING_GATE_NODE', 'FORGOTTEN_MARKET_NODE', 'KING_OF_GHOSTS_TERRACE_NODE'
)
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 2, 2, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'SPIRIT_HERB'
WHERE mn.code IN ('SPIRIT_FIELD_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'BRINE_SPIRIT_INK'
WHERE mn.code IN ('QINGYUN_MARKET', 'SALT_MIST_MARKET_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'RUIN_SWORD_FRAGMENT'
WHERE mn.code IN ('ANCIENT_RUINS_NODE', 'COLD_PALACE_OUTER_WALL_NODE', 'ICE_SOUL_STELE_NODE', 'VOID_COMPASS_PLATFORM_NODE', 'UNDERWORLD_ARCHIVE_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'WATER_SPIRIT_SHELL'
WHERE mn.code IN (
    'QINGXI_FERRY_NODE', 'TIDE_SOUND_PORT_NODE', 'MOON_TIDE_COVE_NODE', 'TIDE_KING_SHRINE_NODE', 'BLACK_ICE_FERRY_NODE',
    'FROST_STAR_PASS_NODE', 'STORMLIGHT_GATE_NODE', 'MOON_TIDE_REEF_NODE', 'NETHER_STAR_BEACON_NODE', 'GHOST_MIST_OUTER_FERRY_NODE'
)
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 2, 2, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'BLACK_IRON_ORE'
WHERE mn.code IN ('BLACKSTONE_MINE_NODE', 'DEEP_CURRENT_MINE_NODE', 'GLACIER_CRACK_MINE_NODE', 'CLOUD_IRON_MINE_NODE', 'METEOR_CORE_MINE_NODE', 'SOUL_CRYSTAL_MINE_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'BLACK_IRON_ORE'
WHERE mn.code IN ('CORAL_RIFT_GATE_NODE', 'DROWNED_BELL_REEF_NODE', 'EARTHFIRE_FORGE_NODE', 'SCARLET_FLAME_RIDGE_NODE', 'CLOUD_FORGE_OUTER_MARKET_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'FIRE_BONE_CHIP'
WHERE mn.code IN ('FLAME_WASTE_EDGE_NODE', 'WHITE_BEAST_HUNTING_GROUND_NODE', 'WHITE_BONE_PLAIN_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'CORE_LIGHT_FRAGMENT'
WHERE mn.code IN ('CORE_LIGHT_DAIS_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled)
VALUES
    (15101, 15001, 15002, 'FLYING', 0, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15102, 15002, 15001, 'FLYING', 0, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15103, 15001, 15003, 'FLYING', 15, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15104, 15003, 15001, 'FLYING', 15, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15105, 15003, 15004, 'FLYING', 30, 2, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15106, 15004, 15003, 'FLYING', 30, 2, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15107, 15004, 15005, 'FLYING', 45, 4, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15108, 15005, 15004, 'FLYING', 45, 4, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15109, 15001, 15006, 'FLYING', 0, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15110, 15006, 15001, 'FLYING', 0, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15111, 15006, 15003, 'FLYING', 15, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15112, 15003, 15006, 'FLYING', 15, 0, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15113, 15001, 15007, 'FLYING', 20, 1, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15114, 15007, 15001, 'FLYING', 20, 1, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15115, 15007, 15003, 'FLYING', 25, 2, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15116, 15003, 15007, 'FLYING', 25, 2, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15117, 15007, 15008, 'FLYING', 40, 3, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15118, 15008, 15007, 'FLYING', 40, 3, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15119, 15008, 15005, 'FLYING', 35, 4, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15120, 15005, 15008, 'FLYING', 35, 4, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15121, 15005, 15009, 'FLYING', 55, 8, 'FOUNDATION', JSON_OBJECT('minRealm', 'FOUNDATION'), 1),
    (15122, 15009, 15005, 'FLYING', 55, 8, 'FOUNDATION', JSON_OBJECT('minRealm', 'FOUNDATION'), 1),
    (15123, 15008, 15009, 'FLYING', 60, 9, 'FOUNDATION', JSON_OBJECT('minRealm', 'FOUNDATION'), 1),
    (15124, 15009, 15008, 'FLYING', 60, 9, 'FOUNDATION', JSON_OBJECT('minRealm', 'FOUNDATION'), 1),
    (15125, 15005, 15010, 'FLYING', 35, 12, 'GOLDEN_CORE', JSON_OBJECT('minRealm', 'GOLDEN_CORE', 'requires', '金丹初成'), 1),
    (15126, 15010, 15005, 'FLYING', 35, 12, 'GOLDEN_CORE', JSON_OBJECT('minRealm', 'GOLDEN_CORE', 'requires', '金丹初成'), 1)
ON DUPLICATE KEY UPDATE
    route_type = VALUES(route_type),
    travel_seconds = VALUES(travel_seconds),
    spirit_stone_cost = VALUES(spirit_stone_cost),
    min_realm = VALUES(min_realm),
    unlock_rule_json = VALUES(unlock_rule_json),
    enabled = VALUES(enabled);

INSERT INTO npc_template (
    id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds
) VALUES (
    12001,
    'WORLD_BOSS_MINE_ABYSS_TITAN',
    '裂矿渊傀',
    'WORLD_BOSS',
    'QI_REFINING',
    9,
    2200,
    520,
    58,
    20,
    JSON_ARRAY('BASIC_CLAW', 'BASIC_SWORD_QI'),
    JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'enemy_hp_lt_30', 'action', 'BASIC_CLAW'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
    JSON_ARRAY(),
    '世界灵潮凝成的裂矿巨傀，本体气血由世界 Boss 阶段血量承载，房间战斗只记录修士本场造成的有效伤害。',
    '裂矿渊傀踏碎矿脉，巨掌间灵纹灼亮。',
    '巨傀裂隙短暂黯淡，残余灵潮仍在世界各地回卷。',
    '裂矿渊傀震碎护体灵光，将挑战者逼退。',
    3600
) ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    npc_type = VALUES(npc_type),
    realm = VALUES(realm),
    realm_level = VALUES(realm_level),
    max_hp = VALUES(max_hp),
    max_mp = VALUES(max_mp),
    attack = VALUES(attack),
    defense = VALUES(defense),
    skills_json = VALUES(skills_json),
    decision_tree_json = VALUES(decision_tree_json),
    drop_table_json = VALUES(drop_table_json),
    profile_text = VALUES(profile_text),
    opening_line = VALUES(opening_line),
    defeat_line = VALUES(defeat_line),
    victory_line = VALUES(victory_line),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO world_boss_template (
    id, code, name, realm, max_hp, attack, defense, duration_hours, attack_cooldown_seconds, npc_template_id, contribution_reward_json, enabled
) VALUES (
    12001,
    'MINE_ABYSS_TITAN',
    '裂矿渊傀',
    'QI_REFINING',
    180000,
    52,
    18,
    72,
    0,
    12001,
    JSON_ARRAY(
        JSON_OBJECT('code', 'PARTICIPATE', 'label', '参与', 'minDamage', 1, 'reward', JSON_OBJECT('exp', 80, 'spiritStone', 20, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)))),
        JSON_OBJECT('code', 'ASSIST', 'label', '协战', 'minPercent', 0.5, 'reward', JSON_OBJECT('exp', 160, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
        JSON_OBJECT('code', 'MAIN_FORCE', 'label', '主力', 'minPercent', 2, 'reward', JSON_OBJECT('exp', 310, 'spiritStone', 88, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
        JSON_OBJECT('code', 'HEAVY_HIT', 'label', '重创', 'minPercent', 5, 'reward', JSON_OBJECT('exp', 620, 'spiritStone', 180, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 3)))),
        JSON_OBJECT('code', 'VANQUISH', 'label', '斩魔', 'minPercent', 10, 'reward', JSON_OBJECT('exp', 980, 'spiritStone', 320, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2))))
    ),
    1
) ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    realm = VALUES(realm),
    max_hp = VALUES(max_hp),
    attack = VALUES(attack),
    defense = VALUES(defense),
    duration_hours = VALUES(duration_hours),
    attack_cooldown_seconds = VALUES(attack_cooldown_seconds),
    npc_template_id = VALUES(npc_template_id),
    contribution_reward_json = VALUES(contribution_reward_json),
    enabled = VALUES(enabled);

-- Expanded continent map baseline, mirrors V154__expanded_continent_map.sql
INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order)
VALUES
    (1002, 'CANGLAN_SEA', NULL, '沧澜海洲', 'CONTINENT', 'CONTINENT', 'QI_REFINING', 1.35, 4, '东荒之外的第一片大海洲，水系材料、潮汐妖族和海上商路交错。', 110),
    (1003, 'BEIMING_TUNDRA', NULL, '北溟雪原', 'CONTINENT', 'CONTINENT', 'FOUNDATION', 1.85, 6, '极北冰原与寒宫遗址所在大洲，冰系灵材丰厚但环境压制极强。', 210),
    (1004, 'LEIHUO_CLOUDLAND', NULL, '雷火云陆', 'CONTINENT', 'CONTINENT', 'FOUNDATION', 2.05, 7, '悬浮火山、雷泽高原和云炉坊市构成的高风险大陆，适合筑基后期到金丹修士淬炼术法。', 310),
    (1005, 'STARFALL_SEA', NULL, '星陨海', 'CONTINENT', 'CONTINENT', 'GOLDEN_CORE', 2.65, 9, '星砂环海与坠星航路所在大洲，金丹修士在此寻找星核、虚空裂隙和古航图。', 410),
    (1006, 'NETHER_BORDER', NULL, '幽冥边境', 'CONTINENT', 'CONTINENT', 'NASCHANT_SOUL', 3.20, 11, '生死界线外缘，冥河、骨原和旧都残影纠缠，只有元婴修士能稳定往返。', 510),
    (2101, 'TIDE_SOUND_ISLES', 1002, '潮音群岛', 'ZONE', 'RESOURCE', 'QI_REFINING', 1.32, 3, '沧澜海洲近岸群岛，水灵贝、潮藻和海商委托稳定产出。', 120),
    (2102, 'CORAL_RIFT_SEA', 1002, '珊瑚裂海', 'ZONE', 'WILD', 'FOUNDATION', 1.62, 5, '珊瑚断层和暗潮裂隙交错，鲛人、海兽和深海矿脉都从此处显露。', 130),
    (2103, 'MERFOLK_TRADE_PORT', 1002, '鲛人商港', 'ZONE', 'MARKET', 'FOUNDATION', 1.75, 4, '鲛人与散修共管的海上商港，潮汐材料、阵盘和航线情报集中流转。', 140),
    (2201, 'SNOWPINE_BORDER', 1003, '雪松边境', 'ZONE', 'RESOURCE', 'FOUNDATION', 1.78, 5, '北溟外围的雪松林带，寒木、雪髓和冰原妖兽构成筑基中段资源线。', 220),
    (2202, 'BLACK_ICE_LAKE', 1003, '玄冰湖', 'ZONE', 'DUNGEON', 'FOUNDATION', 2.08, 7, '冰湖下方有玄冰裂脉和古兽封痕，适合寻找寒晶与冰魄。', 230),
    (2203, 'BEIMING_COLD_PALACE', 1003, '北溟寒宫', 'ZONE', 'SECT', 'GOLDEN_CORE', 2.36, 8, '寒宫残阙与雪原宗门据点并存，金丹修士可在此接触冰阵和寒魄试炼。', 240),
    (2301, 'RED_SKY_VOLCANO', 1004, '赤霄火山', 'ZONE', 'WILD', 'FOUNDATION', 2.00, 7, '雷火云陆南缘的火山带，赤焰晶、火脉兽和地火炼器机会集中。', 320),
    (2302, 'THUNDER_PLAINS', 1004, '雷鸣高原', 'ZONE', 'WILD', 'GOLDEN_CORE', 2.35, 8, '常年雷暴覆盖的高原，雷砂、云铁和雷禽精怪形成金丹阶段战斗资源线。', 330),
    (2303, 'CLOUD_FORGE_MARKET', 1004, '云炉天市', 'ZONE', 'MARKET', 'GOLDEN_CORE', 2.48, 6, '云炉修士和炼器商会搭起的高空坊市，雷火材料在此定价。', 340),
    (2401, 'STAR_SAND_RING', 1005, '星砂外环', 'ZONE', 'RESOURCE', 'GOLDEN_CORE', 2.55, 7, '星陨海外围环带，星砂、月潮贝和虚光藻是金丹后期的稳定补给。', 420),
    (2402, 'FALLEN_STAR_ROUTE', 1005, '坠星古航路', 'ZONE', 'RUINS', 'GOLDEN_CORE', 2.90, 9, '古代星舟坠落后留下的航路遗迹，星核碎片和虚空怪影同时出现。', 430),
    (2403, 'SKY_VEIL_STAR_GATE', 1005, '天幕星门', 'ZONE', 'DUNGEON', 'NASCHANT_SOUL', 3.05, 10, '星陨海深处的破损星门，通往幽冥边境的航标只在此处稳定。', 440),
    (2501, 'GHOST_MIST_FERRY', 1006, '鬼雾渡口', 'ZONE', 'WILD', 'GOLDEN_CORE', 2.95, 9, '幽冥边境外侧的雾渡，阴灵、渡船和魂灯材料让金丹修士也能短暂停留。', 520),
    (2502, 'NETHER_RIVER_BONEFIELD', 1006, '冥河骨原', 'ZONE', 'DUNGEON', 'NASCHANT_SOUL', 3.25, 11, '冥河冲刷出的白骨平原，魂晶、骨玉和冥兽巡游构成元婴主资源线。', 530),
    (2503, 'YELLOW_SPRING_OLD_CAPITAL', 1006, '黄泉旧都', 'ZONE', 'NECROPOLIS', 'NASCHANT_SOUL', 3.55, 12, '旧都残影仍按古礼轮转，阴司遗卷、命灯灰和古魂王庭都在此沉积。', 540)
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    name = VALUES(name),
    hierarchy_type = VALUES(hierarchy_type),
    region_type = VALUES(region_type),
    min_realm = VALUES(min_realm),
    cultivation_rate = VALUES(cultivation_rate),
    risk_level = VALUES(risk_level),
    description = VALUES(description),
    sort_order = VALUES(sort_order);

INSERT INTO map_node (id, code, region_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, resource_tags_json, encounter_tags_json, unlock_rule_json, description, sort_order, enabled)
VALUES
    (16001, 'TIDE_SOUND_PORT_NODE', 2101, '潮音外港', 'PORT', '', '沧澜海洲', '潮音群岛', 3, 66, JSON_ARRAY('潮汐贝', '水系材料', '海商线索'), JSON_ARRAY('海盗散修', '潮汐小妖'), JSON_OBJECT('minRealm', 'QI_REFINING'), '东荒出海后的第一处补给港，适合练气后期接触海洲商路。', 1100, 1),
    (16002, 'BLUE_REED_SHOAL_NODE', 2101, '青芦浅滩', 'MARSH', '', '沧澜海洲', '潮音群岛', 4, 70, JSON_ARRAY('青芦根', '水灵贝', '潮湿灵草'), JSON_ARRAY('滩涂蟹妖', '水蜥'), JSON_OBJECT('minRealm', 'QI_REFINING'), '潮音群岛边缘的浅滩，灵草产出稳定但涨潮会带来水妖。', 1110, 1),
    (16003, 'MOON_TIDE_COVE_NODE', 2101, '月潮湾', 'FERRY', '', '沧澜海洲', '潮音群岛', 4, 74, JSON_ARRAY('月潮贝', '潮汐水精', '航线情报'), JSON_ARRAY('夜潮妖鱼', '巡湾鲛卫'), JSON_OBJECT('minRealm', 'QI_REFINING'), '月夜涨潮时灵贝浮上海面，是群岛通往裂海的天然中转湾。', 1120, 1),
    (16004, 'SALT_MIST_MARKET_NODE', 2101, '盐雾小市', 'MARKET', '', '沧澜海洲', '潮音群岛', 3, 62, JSON_ARRAY('海盐灵晶', '低阶阵盘', '补给', '行商线索'), JSON_ARRAY('走私海修'), JSON_OBJECT('minRealm', 'QI_REFINING'), '雾气遮蔽的临时海市，低阶材料可在此换成航海补给。', 1130, 1),
    (16005, 'CORAL_RIFT_GATE_NODE', 2102, '珊瑚裂门', 'REEF', '', '沧澜海洲', '珊瑚裂海', 5, 78, JSON_ARRAY('珊瑚骨', '水火珊瑚', '裂海矿屑'), JSON_ARRAY('裂海鲨妖', '珊瑚守卫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '进入裂海的第一道珊瑚断门，筑基修士开始面对深水压制。', 1140, 1),
    (16006, 'DROWNED_BELL_REEF_NODE', 2102, '沉钟暗礁', 'RUINS', '', '沧澜海洲', '珊瑚裂海', 6, 82, JSON_ARRAY('沉钟铜片', '潮音残纹', '深海矿'), JSON_ARRAY('暗礁灵傀', '溺魂'), JSON_OBJECT('minRealm', 'FOUNDATION'), '海底古钟碎裂成礁，潮音残纹适合制符和阵法推演。', 1150, 1),
    (16007, 'DEEP_CURRENT_MINE_NODE', 2102, '深流矿眼', 'MINE', '', '沧澜海洲', '珊瑚裂海', 7, 86, JSON_ARRAY('深流玄铁', '海脉晶', '水系炼器材料'), JSON_ARRAY('矿眼海兽', '水压精怪'), JSON_OBJECT('minRealm', 'FOUNDATION'), '海流卷出玄铁矿眼，资源价值高但采掘风险同步上升。', 1160, 1),
    (16008, 'MERFOLK_OUTER_PORT_NODE', 2103, '鲛人外埠', 'PORT', '', '沧澜海洲', '鲛人商港', 5, 80, JSON_ARRAY('鲛绡', '潮汐契书', '商港情报'), JSON_ARRAY('鲛卫试探', '海商护卫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '鲛人商港的外层交易区，外来修士需用材料和信誉换取通行。', 1170, 1),
    (16009, 'PEARL_LEDGER_HALL_NODE', 2103, '珠账楼', 'MARKET', '', '沧澜海洲', '鲛人商港', 5, 76, JSON_ARRAY('灵珠账册', '鲛绡', '海贸订单'), JSON_ARRAY('账楼护卫', '契约海灵'), JSON_OBJECT('minRealm', 'FOUNDATION'), '商港定价与求购集中处，适合把海洲材料回流到坊市和副业。', 1180, 1),
    (16010, 'TIDE_KING_SHRINE_NODE', 2103, '潮王旧祠', 'RUINS', '', '沧澜海洲', '鲛人商港', 7, 88, JSON_ARRAY('潮王残玉', '海祭铭文', '水系金丹材料'), JSON_ARRAY('潮王残影', '深祠守灵'), JSON_OBJECT('minRealm', 'FOUNDATION'), '旧祠深处残留潮王法印，是海洲通往更高阶大洲的门槛。', 1190, 1),
    (16101, 'SNOWPINE_GATE_NODE', 2201, '雪松关', 'FIELD', '', '北溟雪原', '雪松边境', 5, 72, JSON_ARRAY('寒松脂', '雪线药草', '冰原路引'), JSON_ARRAY('雪狼妖', '寒鸦群'), JSON_OBJECT('minRealm', 'FOUNDATION'), '北溟雪原南侧关口，寒风会压低练气修士的行动能力。', 2100, 1),
    (16102, 'FROST_MOSS_VALLEY_NODE', 2201, '霜苔谷', 'FOREST', '', '北溟雪原', '雪松边境', 6, 76, JSON_ARRAY('霜苔', '寒脉草', '雪松木'), JSON_ARRAY('霜甲鹿妖', '雪线游魂'), JSON_OBJECT('minRealm', 'FOUNDATION'), '霜苔覆盖的低谷，冰木材料和药草形成稳定采集点。', 2110, 1),
    (16103, 'WHITE_BEAST_HUNTING_GROUND_NODE', 2201, '白兽猎场', 'BEAST_DEN', '', '北溟雪原', '雪松边境', 7, 74, JSON_ARRAY('白兽骨', '寒皮', '妖丹碎片'), JSON_ARRAY('白熊妖', '雪豹妖', '猎场首领'), JSON_OBJECT('minRealm', 'FOUNDATION'), '北溟外缘的妖兽猎场，适合筑基修士打磨持久战能力。', 2120, 1),
    (16104, 'BLACK_ICE_FERRY_NODE', 2202, '玄冰渡', 'FERRY', '', '北溟雪原', '玄冰湖', 7, 82, JSON_ARRAY('玄冰片', '寒湖水精', '渡湖情报'), JSON_ARRAY('冰湖水魅', '寒舟守卫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '玄冰湖上的固定渡点，湖面裂隙决定后续路线风险。', 2130, 1),
    (16105, 'MIRROR_ICE_LAKE_NODE', 2202, '镜冰湖心', 'ICE_FIELD', '', '北溟雪原', '玄冰湖', 8, 88, JSON_ARRAY('镜冰晶', '冰魄露', '寒阵纹'), JSON_ARRAY('镜影妖', '冰魄灵'), JSON_OBJECT('minRealm', 'FOUNDATION'), '湖心冰面映照心神，资源品质提升的同时容易触发幻影战斗。', 2140, 1),
    (16106, 'GLACIER_CRACK_MINE_NODE', 2202, '冰裂矿脊', 'MINE', '', '北溟雪原', '玄冰湖', 8, 92, JSON_ARRAY('冰裂玄晶', '寒铁', '冰系炼器材料'), JSON_ARRAY('冰脊守卫', '裂隙寒虫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '冰脊下埋着寒铁矿脉，是北溟装备材料的主要来源。', 2150, 1),
    (16107, 'COLD_PALACE_OUTER_WALL_NODE', 2203, '寒宫外垣', 'RUINS', '', '北溟雪原', '北溟寒宫', 8, 96, JSON_ARRAY('寒宫瓦片', '冰阵残符', '金丹寒材'), JSON_ARRAY('寒宫残傀', '冰阵守影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '寒宫外层残墙仍保留冰阵压力，金丹修士才能稳定破阵。', 2160, 1),
    (16108, 'ICE_SOUL_STELE_NODE', 2203, '冰魄碑林', 'RUINS', '', '北溟雪原', '北溟寒宫', 9, 101, JSON_ARRAY('冰魄碑砂', '寒魂墨', '冰阵拓本'), JSON_ARRAY('碑林寒魂', '冰魄试炼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '碑林记录寒宫旧法，探索收益偏向制符、阵法和金丹神识。', 2170, 1),
    (16109, 'AURORA_COLD_POOL_NODE', 2203, '极光寒潭', 'CAVE', '', '北溟雪原', '北溟寒宫', 9, 108, JSON_ARRAY('极光寒水', '寒潭珠', '凝神材料'), JSON_ARRAY('寒潭蛟影', '极光灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '极光照入寒潭后凝成稀有水材，适合金丹后期温养神识。', 2180, 1),
    (16110, 'BEIMING_COLD_MARKET_NODE', 2203, '北溟寒市', 'MARKET', '', '北溟雪原', '北溟寒宫', 7, 94, JSON_ARRAY('寒市订单', '冰系材料', '高阶补给'), JSON_ARRAY('寒市护法'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '寒宫外形成的高阶小市，冰系资源可在此回流交易。', 2190, 1),
    (16111, 'FROST_STAR_PASS_NODE', 2203, '霜星关', 'FERRY', '', '北溟雪原', '北溟寒宫', 9, 104, JSON_ARRAY('霜星令', '极北星砂', '跨洲路引'), JSON_ARRAY('霜星守卫', '寒空妖禽'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '北溟通向雷火云陆与星陨航线的高空关隘。', 2200, 1),
    (16201, 'RED_SKY_ASH_PORT_NODE', 2301, '赤霄灰港', 'PORT', '', '雷火云陆', '赤霄火山', 7, 84, JSON_ARRAY('火山灰晶', '赤焰砂', '火路线索'), JSON_ARRAY('灰翼火鸦', '火脉散修'), JSON_OBJECT('minRealm', 'FOUNDATION'), '雷火云陆南缘的落脚港，灰晶和赤焰砂支撑筑基炼器线。', 3100, 1),
    (16202, 'LAVA_BONE_FIELD_NODE', 2301, '熔骨原', 'WASTELAND', '', '雷火云陆', '赤霄火山', 8, 88, JSON_ARRAY('熔骨', '火骨片', '赤脉药灰'), JSON_ARRAY('熔骨兽', '火毒虫群'), JSON_OBJECT('minRealm', 'FOUNDATION'), '火山骨原会持续消耗护体灵力，收益偏向火系材料。', 3110, 1),
    (16203, 'EARTHFIRE_FORGE_NODE', 2301, '地火炉窟', 'VOLCANO', '', '雷火云陆', '赤霄火山', 8, 94, JSON_ARRAY('地火精', '炉心灰晶', '炼器火种'), JSON_ARRAY('炉窟火灵', '熔岩傀儡'), JSON_OBJECT('minRealm', 'FOUNDATION'), '天然地火汇入炉窟，是筑基到金丹过渡装备的重要材料点。', 3120, 1),
    (16204, 'SCARLET_FLAME_RIDGE_NODE', 2301, '绛焰岭', 'VOLCANO', '', '雷火云陆', '赤霄火山', 9, 98, JSON_ARRAY('绛焰晶', '火脉鳞', '赤霄矿'), JSON_ARRAY('绛焰蜥王', '火岭精英'), JSON_OBJECT('minRealm', 'FOUNDATION'), '火脉最活跃的山岭，精英敌人与稀有矿材同时出现。', 3130, 1),
    (16205, 'THUNDER_EDGE_STEPPE_NODE', 2302, '雷缘草原', 'THUNDER', '', '雷火云陆', '雷鸣高原', 8, 96, JSON_ARRAY('雷击草', '云铁屑', '雷纹皮'), JSON_ARRAY('雷角犀', '电纹狼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '雷鸣高原边缘草原，金丹修士开始适应持续雷压。', 3140, 1),
    (16206, 'CLOUD_IRON_MINE_NODE', 2302, '云铁矿台', 'MINE', '', '雷火云陆', '雷鸣高原', 9, 102, JSON_ARRAY('云铁', '雷砂', '高阶炼器材料'), JSON_ARRAY('矿台雷傀', '云铁守兽'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '浮空矿台吸附雷砂，适合打造雷火类金丹装备。', 3150, 1),
    (16207, 'THUNDER_TRIAL_ALTAR_NODE', 2302, '雷劫试坛', 'THUNDER', '', '雷火云陆', '雷鸣高原', 10, 108, JSON_ARRAY('劫雷残纹', '雷心石', '试炼令'), JSON_ARRAY('劫雷化身', '雷坛守影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '高原中心的试炼坛，风险高但能产出雷法与突破相关线索。', 3160, 1),
    (16208, 'CLOUD_FORGE_OUTER_MARKET_NODE', 2303, '云炉外市', 'MARKET', '', '雷火云陆', '云炉天市', 7, 94, JSON_ARRAY('云炉订单', '雷火补给', '炼器图样'), JSON_ARRAY('商会护卫'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '云炉天市外层，材料交易、装备委托和跨洲航线在此汇合。', 3170, 1),
    (16209, 'SKY_ANVIL_TERRACE_NODE', 2303, '天砧台', 'SKY_CITY', '', '雷火云陆', '云炉天市', 9, 106, JSON_ARRAY('天砧碎铁', '云炉火印', '雷火金丹材料'), JSON_ARRAY('天砧炉灵', '云匠试炼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '高空锻台承接雷火，适合金丹修士推进高阶装备线。', 3180, 1),
    (16210, 'STORMLIGHT_GATE_NODE', 2303, '风雷天门', 'FERRY', '', '雷火云陆', '云炉天市', 10, 112, JSON_ARRAY('风雷令', '天门星砂', '跨洲航标'), JSON_ARRAY('风雷守门人', '天门雷禽'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '通往星陨海的风雷门户，只有稳定金丹灵压才能通过。', 3190, 1),
    (16301, 'STAR_SAND_OUTPOST_NODE', 2401, '星砂前哨', 'PORT', '', '星陨海', '星砂外环', 8, 104, JSON_ARRAY('星砂', '虚光藻', '星海路引'), JSON_ARRAY('星砂盗修', '虚光小妖'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '星陨海外环前哨，金丹修士在此校准星海航线。', 4100, 1),
    (16302, 'MOON_TIDE_REEF_NODE', 2401, '月汐礁', 'REEF', '', '星陨海', '星砂外环', 8, 108, JSON_ARRAY('月潮贝', '星潮珊瑚', '月华水精'), JSON_ARRAY('月汐妖鱼', '星礁灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '星月潮汐交汇的礁群，水系与星系材料少量重叠。', 4110, 1),
    (16303, 'SILVER_SAND_BELT_NODE', 2401, '银砂带', 'STAR_SEA', '', '星陨海', '星砂外环', 9, 112, JSON_ARRAY('银星砂', '星核尘', '虚空药引'), JSON_ARRAY('银砂游灵', '星潮妖'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '外环主资源带，星砂品质稳定但会吸引虚光妖物。', 4120, 1),
    (16304, 'STAR_WHALE_GRAVE_NODE', 2401, '星鲸骨湾', 'BEAST_DEN', '', '星陨海', '星砂外环', 9, 116, JSON_ARRAY('星鲸骨', '鲸油灵脂', '星海兽材'), JSON_ARRAY('星鲸残魂', '骨湾兽群'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '古星鲸尸骨形成的湾区，是高阶兽材与魂材交错点。', 4130, 1),
    (16305, 'FALLEN_MAST_RUINS_NODE', 2402, '坠桅遗址', 'RUINS', '', '星陨海', '坠星古航路', 9, 118, JSON_ARRAY('星舟木', '古航图残页', '星盘碎片'), JSON_ARRAY('古舟傀儡', '航路残影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '坠毁星舟的外层遗址，可追溯古航线和星盘材料。', 4140, 1),
    (16306, 'VOID_COMPASS_PLATFORM_NODE', 2402, '虚罗盘台', 'RUINS', '', '星陨海', '坠星古航路', 10, 122, JSON_ARRAY('虚罗盘碎片', '空间纹', '高阶阵材'), JSON_ARRAY('罗盘守影', '虚空裂灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '古航路的定位台仍在转动，空间材料和虚空敌人都会在此出现。', 4150, 1),
    (16307, 'METEOR_CORE_MINE_NODE', 2402, '陨核矿坑', 'MINE', '', '星陨海', '坠星古航路', 10, 128, JSON_ARRAY('陨核碎片', '星铁', '金丹后期炼器材料'), JSON_ARRAY('陨核守兽', '星铁傀儡'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '坠星核心砸出的矿坑，产出质量高且战斗强度稳定上升。', 4160, 1),
    (16308, 'ANCIENT_STAR_DOCK_NODE', 2402, '古星坞', 'PORT', '', '星陨海', '坠星古航路', 10, 124, JSON_ARRAY('星坞订单', '古舟零件', '跨界补给'), JSON_ARRAY('星坞护卫', '失控舟灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '古代星舟停靠坞，修复航标后才能触达天幕星门。', 4170, 1),
    (16309, 'SKY_VEIL_GATE_MARKET_NODE', 2403, '天幕关市', 'MARKET', '', '星陨海', '天幕星门', 9, 120, JSON_ARRAY('星门路引', '虚空补给', '高阶订单'), JSON_ARRAY('关市巡修'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '星门外层关市，元婴航线、星门令和幽冥渡资在此定价。', 4180, 1),
    (16310, 'BROKEN_STAR_GATE_NODE', 2403, '破星门', 'VOID_RIFT', '', '星陨海', '天幕星门', 11, 134, JSON_ARRAY('星门碎晶', '虚空裂片', '元婴空间材料'), JSON_ARRAY('星门裂影', '虚空兽'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '破损星门仍能短暂打开虚空裂隙，非元婴修士难以承受。', 4190, 1),
    (16311, 'VOID_TIDE_OBSERVATORY_NODE', 2403, '虚潮观星台', 'SKY_CITY', '', '星陨海', '天幕星门', 11, 138, JSON_ARRAY('虚潮星图', '观星玉', '空间阵图'), JSON_ARRAY('观星残魂', '虚潮灵'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '观星台记录虚潮涨落，是进入幽冥边境前的关键情报点。', 4200, 1),
    (16312, 'NETHER_STAR_BEACON_NODE', 2403, '冥星航标', 'FERRY', '', '星陨海', '天幕星门', 12, 140, JSON_ARRAY('冥星灯芯', '跨界航标', '魂灯材料'), JSON_ARRAY('冥星守影', '虚空渡灵'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '星门深处的幽冥航标，指向鬼雾渡口。', 4210, 1),
    (16401, 'GHOST_MIST_OUTER_FERRY_NODE', 2501, '鬼雾外渡', 'FERRY', '', '幽冥边境', '鬼雾渡口', 10, 118, JSON_ARRAY('魂灯芯', '鬼雾露', '阴路文书'), JSON_ARRAY('鬼雾船夫', '阴风小鬼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '幽冥边境外侧渡点，金丹修士可短暂停留但难以深入。', 5100, 1),
    (16402, 'SOUL_LAMP_WHARF_NODE', 2501, '魂灯栈桥', 'PORT', '', '幽冥边境', '鬼雾渡口', 10, 122, JSON_ARRAY('魂灯油', '阴木板', '渡口契书'), JSON_ARRAY('魂灯守卫', '无面渡客'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '魂灯照亮的栈桥，渡资、阴材和幽冥委托在此汇合。', 5110, 1),
    (16403, 'ASH_REED_MARSH_NODE', 2501, '灰芦沼', 'MARSH', '', '幽冥边境', '鬼雾渡口', 11, 126, JSON_ARRAY('灰芦根', '阴湿药草', '魂泥'), JSON_ARRAY('沼泽阴灵', '灰芦鬼虫'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '鬼雾内侧的灰芦沼，资源带有强烈阴性反噬。', 5120, 1),
    (16404, 'NETHER_RIVER_SHOAL_NODE', 2502, '冥河浅濑', 'ABYSS', '', '幽冥边境', '冥河骨原', 11, 132, JSON_ARRAY('冥河砂', '魂晶碎片', '阴水精'), JSON_ARRAY('冥河鱼妖', '浅濑幽魂'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '冥河冲刷出的浅濑，是元婴修士开始稳定收集魂晶的地点。', 5130, 1),
    (16405, 'WHITE_BONE_PLAIN_NODE', 2502, '白骨平原', 'BEAST_DEN', '', '幽冥边境', '冥河骨原', 12, 136, JSON_ARRAY('白骨玉', '冥兽骨', '魂火残渣'), JSON_ARRAY('白骨冥兽', '骨原巡影'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '骨原上冥兽频繁出没，战斗收益高且失败代价大。', 5140, 1),
    (16406, 'SOUL_CRYSTAL_MINE_NODE', 2502, '魂晶矿窟', 'MINE', '', '幽冥边境', '冥河骨原', 12, 142, JSON_ARRAY('魂晶', '黑骨矿', '元婴炼器材料'), JSON_ARRAY('魂晶矿灵', '黑骨傀儡'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '冥河下层矿窟，魂晶是元婴装备和阵法的重要材料。', 5150, 1),
    (16407, 'YELLOW_SPRING_GATE_NODE', 2503, '黄泉城门', 'NECROPOLIS', '', '幽冥边境', '黄泉旧都', 13, 146, JSON_ARRAY('旧都砖', '命灯灰', '阴司令牌'), JSON_ARRAY('黄泉门卒', '旧都阴兵'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '旧都城门仍有阴兵巡逻，是进入核心区的第一道试炼。', 5160, 1),
    (16408, 'FORGOTTEN_MARKET_NODE', 2503, '忘川旧市', 'MARKET', '', '幽冥边境', '黄泉旧都', 12, 138, JSON_ARRAY('忘川契书', '阴司订单', '高阶魂材'), JSON_ARRAY('旧市牙人', '契约鬼商'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '旧都残存的阴市，魂材交易与高阶委托同时出现。', 5170, 1),
    (16409, 'UNDERWORLD_ARCHIVE_NODE', 2503, '阴司藏卷楼', 'RUINS', '', '幽冥边境', '黄泉旧都', 13, 150, JSON_ARRAY('阴司遗卷', '判词残页', '魂契墨'), JSON_ARRAY('藏卷书灵', '判官残影'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '藏卷楼保存旧都法度残页，偏向神识、阵法和剧情线索。', 5180, 1),
    (16410, 'KING_OF_GHOSTS_TERRACE_NODE', 2503, '万魂王庭', 'ABYSS', '', '幽冥边境', '黄泉旧都', 14, 158, JSON_ARRAY('万魂玉', '王庭残印', '元婴突破线索'), JSON_ARRAY('万魂王影', '旧都精英'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '旧都最深处的王庭残台，是当前地图最高风险与最高收益节点。', 5190, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_id = VALUES(region_id),
    node_type = VALUES(node_type),
    parent_code = VALUES(parent_code),
    continent_name = VALUES(continent_name),
    zone_name = VALUES(zone_name),
    danger_level = VALUES(danger_level),
    spirit_density = VALUES(spirit_density),
    resource_tags_json = VALUES(resource_tags_json),
    encounter_tags_json = VALUES(encounter_tags_json),
    unlock_rule_json = VALUES(unlock_rule_json),
    description = VALUES(description),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'SPIRIT_HERB'
WHERE mn.code IN (
    'OUTER_SECT_HILL_NODE', 'MIST_FOREST_NODE', 'CAVE_ABODE_NODE', 'BLUE_REED_SHOAL_NODE', 'MERFOLK_OUTER_PORT_NODE', 'PEARL_LEDGER_HALL_NODE',
    'SNOWPINE_GATE_NODE', 'FROST_MOSS_VALLEY_NODE', 'MIRROR_ICE_LAKE_NODE', 'AURORA_COLD_POOL_NODE', 'BEIMING_COLD_MARKET_NODE',
    'RED_SKY_ASH_PORT_NODE', 'LAVA_BONE_FIELD_NODE', 'THUNDER_EDGE_STEPPE_NODE', 'THUNDER_TRIAL_ALTAR_NODE', 'SKY_ANVIL_TERRACE_NODE',
    'STAR_SAND_OUTPOST_NODE', 'SILVER_SAND_BELT_NODE', 'STAR_WHALE_GRAVE_NODE', 'FALLEN_MAST_RUINS_NODE', 'ANCIENT_STAR_DOCK_NODE',
    'SKY_VEIL_GATE_MARKET_NODE', 'BROKEN_STAR_GATE_NODE', 'VOID_TIDE_OBSERVATORY_NODE', 'SOUL_LAMP_WHARF_NODE', 'ASH_REED_MARSH_NODE',
    'NETHER_RIVER_SHOAL_NODE', 'YELLOW_SPRING_GATE_NODE', 'FORGOTTEN_MARKET_NODE', 'KING_OF_GHOSTS_TERRACE_NODE'
)
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 2, 2, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'SPIRIT_HERB'
WHERE mn.code IN ('SPIRIT_FIELD_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'BRINE_SPIRIT_INK'
WHERE mn.code IN ('QINGYUN_MARKET', 'SALT_MIST_MARKET_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'RUIN_SWORD_FRAGMENT'
WHERE mn.code IN ('ANCIENT_RUINS_NODE', 'COLD_PALACE_OUTER_WALL_NODE', 'ICE_SOUL_STELE_NODE', 'VOID_COMPASS_PLATFORM_NODE', 'UNDERWORLD_ARCHIVE_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'WATER_SPIRIT_SHELL'
WHERE mn.code IN (
    'QINGXI_FERRY_NODE', 'TIDE_SOUND_PORT_NODE', 'MOON_TIDE_COVE_NODE', 'TIDE_KING_SHRINE_NODE', 'BLACK_ICE_FERRY_NODE',
    'FROST_STAR_PASS_NODE', 'STORMLIGHT_GATE_NODE', 'MOON_TIDE_REEF_NODE', 'NETHER_STAR_BEACON_NODE', 'GHOST_MIST_OUTER_FERRY_NODE'
)
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 2, 2, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'BLACK_IRON_ORE'
WHERE mn.code IN ('BLACKSTONE_MINE_NODE', 'DEEP_CURRENT_MINE_NODE', 'GLACIER_CRACK_MINE_NODE', 'CLOUD_IRON_MINE_NODE', 'METEOR_CORE_MINE_NODE', 'SOUL_CRYSTAL_MINE_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'BLACK_IRON_ORE'
WHERE mn.code IN ('CORAL_RIFT_GATE_NODE', 'DROWNED_BELL_REEF_NODE', 'EARTHFIRE_FORGE_NODE', 'SCARLET_FLAME_RIDGE_NODE', 'CLOUD_FORGE_OUTER_MARKET_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'FIRE_BONE_CHIP'
WHERE mn.code IN ('FLAME_WASTE_EDGE_NODE', 'WHITE_BEAST_HUNTING_GROUND_NODE', 'WHITE_BONE_PLAIN_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 170000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 100, 1
FROM map_node mn
JOIN item_template item ON item.code = 'CORE_LIGHT_FRAGMENT'
WHERE mn.code IN ('CORE_LIGHT_DAIS_NODE')
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled)
VALUES
    (16101, 15007, 16001, 'SEA', 80, 15, 'QI_REFINING', JSON_OBJECT('route', '东荒出海', 'tier', 'nearSea'), 1),
    (16102, 16001, 15007, 'SEA', 80, 15, 'QI_REFINING', JSON_OBJECT('route', '返航东荒', 'tier', 'nearSea'), 1),
    (16103, 16001, 16002, 'SEA', 35, 3, 'QI_REFINING', JSON_OBJECT('route', '群岛近岸'), 1),
    (16104, 16002, 16001, 'SEA', 35, 3, 'QI_REFINING', JSON_OBJECT('route', '群岛近岸'), 1),
    (16105, 16002, 16003, 'SEA', 40, 4, 'QI_REFINING', JSON_OBJECT('route', '浅滩月潮'), 1),
    (16106, 16003, 16002, 'SEA', 40, 4, 'QI_REFINING', JSON_OBJECT('route', '浅滩月潮'), 1),
    (16107, 16003, 16004, 'SEA', 30, 3, 'QI_REFINING', JSON_OBJECT('route', '潮音商路'), 1),
    (16108, 16004, 16003, 'SEA', 30, 3, 'QI_REFINING', JSON_OBJECT('route', '潮音商路'), 1),
    (16109, 16003, 16005, 'SEA', 55, 8, 'FOUNDATION', JSON_OBJECT('route', '入裂海', 'minRealm', 'FOUNDATION'), 1),
    (16110, 16005, 16003, 'SEA', 55, 8, 'FOUNDATION', JSON_OBJECT('route', '出裂海', 'minRealm', 'FOUNDATION'), 1),
    (16111, 16005, 16006, 'SEA', 50, 9, 'FOUNDATION', JSON_OBJECT('route', '裂海暗礁'), 1),
    (16112, 16006, 16005, 'SEA', 50, 9, 'FOUNDATION', JSON_OBJECT('route', '裂海暗礁'), 1),
    (16113, 16006, 16007, 'SEA', 60, 11, 'FOUNDATION', JSON_OBJECT('route', '深流矿线'), 1),
    (16114, 16007, 16006, 'SEA', 60, 11, 'FOUNDATION', JSON_OBJECT('route', '深流矿线'), 1),
    (16115, 16007, 16008, 'SEA', 65, 12, 'FOUNDATION', JSON_OBJECT('route', '鲛港外埠'), 1),
    (16116, 16008, 16007, 'SEA', 65, 12, 'FOUNDATION', JSON_OBJECT('route', '鲛港外埠'), 1),
    (16117, 16008, 16009, 'SEA', 35, 6, 'FOUNDATION', JSON_OBJECT('route', '商港内线'), 1),
    (16118, 16009, 16008, 'SEA', 35, 6, 'FOUNDATION', JSON_OBJECT('route', '商港内线'), 1),
    (16119, 16009, 16010, 'SEA', 70, 14, 'FOUNDATION', JSON_OBJECT('route', '潮王旧祠'), 1),
    (16120, 16010, 16009, 'SEA', 70, 14, 'FOUNDATION', JSON_OBJECT('route', '潮王旧祠'), 1),
    (16121, 15009, 16101, 'FLYING', 95, 18, 'FOUNDATION', JSON_OBJECT('route', '炎荒北上', 'minRealm', 'FOUNDATION'), 1),
    (16122, 16101, 15009, 'FLYING', 95, 18, 'FOUNDATION', JSON_OBJECT('route', '南返炎荒', 'minRealm', 'FOUNDATION'), 1),
    (16123, 16010, 16101, 'SEA', 120, 26, 'FOUNDATION', JSON_OBJECT('route', '海洲北渡', 'minRealm', 'FOUNDATION'), 1),
    (16124, 16101, 16010, 'SEA', 120, 26, 'FOUNDATION', JSON_OBJECT('route', '海洲南渡', 'minRealm', 'FOUNDATION'), 1),
    (16125, 16101, 16102, 'FLYING', 45, 7, 'FOUNDATION', JSON_OBJECT('route', '雪松外线'), 1),
    (16126, 16102, 16101, 'FLYING', 45, 7, 'FOUNDATION', JSON_OBJECT('route', '雪松外线'), 1),
    (16127, 16102, 16103, 'FLYING', 55, 9, 'FOUNDATION', JSON_OBJECT('route', '猎场线'), 1),
    (16128, 16103, 16102, 'FLYING', 55, 9, 'FOUNDATION', JSON_OBJECT('route', '猎场线'), 1),
    (16129, 16103, 16104, 'FLYING', 60, 11, 'FOUNDATION', JSON_OBJECT('route', '渡湖线'), 1),
    (16130, 16104, 16103, 'FLYING', 60, 11, 'FOUNDATION', JSON_OBJECT('route', '渡湖线'), 1),
    (16131, 16104, 16105, 'FLYING', 50, 10, 'FOUNDATION', JSON_OBJECT('route', '湖心线'), 1),
    (16132, 16105, 16104, 'FLYING', 50, 10, 'FOUNDATION', JSON_OBJECT('route', '湖心线'), 1),
    (16133, 16105, 16106, 'FLYING', 60, 13, 'FOUNDATION', JSON_OBJECT('route', '冰裂矿线'), 1),
    (16134, 16106, 16105, 'FLYING', 60, 13, 'FOUNDATION', JSON_OBJECT('route', '冰裂矿线'), 1),
    (16135, 16106, 16107, 'FLYING', 70, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '寒宫外垣', 'minRealm', 'GOLDEN_CORE'), 1),
    (16136, 16107, 16106, 'FLYING', 70, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '寒宫外垣', 'minRealm', 'GOLDEN_CORE'), 1),
    (16137, 16107, 16108, 'FLYING', 55, 14, 'GOLDEN_CORE', JSON_OBJECT('route', '碑林线'), 1),
    (16138, 16108, 16107, 'FLYING', 55, 14, 'GOLDEN_CORE', JSON_OBJECT('route', '碑林线'), 1),
    (16139, 16108, 16109, 'FLYING', 60, 16, 'GOLDEN_CORE', JSON_OBJECT('route', '寒潭线'), 1),
    (16140, 16109, 16108, 'FLYING', 60, 16, 'GOLDEN_CORE', JSON_OBJECT('route', '寒潭线'), 1),
    (16141, 16109, 16110, 'FLYING', 50, 14, 'GOLDEN_CORE', JSON_OBJECT('route', '寒市线'), 1),
    (16142, 16110, 16109, 'FLYING', 50, 14, 'GOLDEN_CORE', JSON_OBJECT('route', '寒市线'), 1),
    (16143, 16110, 16111, 'FLYING', 65, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '霜星关'), 1),
    (16144, 16111, 16110, 'FLYING', 65, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '霜星关'), 1),
    (16145, 15009, 16201, 'FLYING', 90, 20, 'FOUNDATION', JSON_OBJECT('route', '炎荒入云陆', 'minRealm', 'FOUNDATION'), 1),
    (16146, 16201, 15009, 'FLYING', 90, 20, 'FOUNDATION', JSON_OBJECT('route', '云陆返炎荒', 'minRealm', 'FOUNDATION'), 1),
    (16147, 16111, 16201, 'FLYING', 115, 30, 'GOLDEN_CORE', JSON_OBJECT('route', '霜星入雷火', 'minRealm', 'GOLDEN_CORE'), 1),
    (16148, 16201, 16111, 'FLYING', 115, 30, 'GOLDEN_CORE', JSON_OBJECT('route', '雷火返霜星', 'minRealm', 'GOLDEN_CORE'), 1),
    (16149, 16201, 16202, 'FLYING', 50, 10, 'FOUNDATION', JSON_OBJECT('route', '火山灰线'), 1),
    (16150, 16202, 16201, 'FLYING', 50, 10, 'FOUNDATION', JSON_OBJECT('route', '火山灰线'), 1),
    (16151, 16202, 16203, 'FLYING', 55, 12, 'FOUNDATION', JSON_OBJECT('route', '地火线'), 1),
    (16152, 16203, 16202, 'FLYING', 55, 12, 'FOUNDATION', JSON_OBJECT('route', '地火线'), 1),
    (16153, 16203, 16204, 'FLYING', 65, 16, 'FOUNDATION', JSON_OBJECT('route', '绛焰岭'), 1),
    (16154, 16204, 16203, 'FLYING', 65, 16, 'FOUNDATION', JSON_OBJECT('route', '绛焰岭'), 1),
    (16155, 16204, 16205, 'FLYING', 75, 20, 'GOLDEN_CORE', JSON_OBJECT('route', '雷缘草原', 'minRealm', 'GOLDEN_CORE'), 1),
    (16156, 16205, 16204, 'FLYING', 75, 20, 'GOLDEN_CORE', JSON_OBJECT('route', '雷缘草原', 'minRealm', 'GOLDEN_CORE'), 1),
    (16157, 16205, 16206, 'FLYING', 55, 16, 'GOLDEN_CORE', JSON_OBJECT('route', '云铁矿线'), 1),
    (16158, 16206, 16205, 'FLYING', 55, 16, 'GOLDEN_CORE', JSON_OBJECT('route', '云铁矿线'), 1),
    (16159, 16206, 16207, 'FLYING', 70, 22, 'GOLDEN_CORE', JSON_OBJECT('route', '雷劫试坛'), 1),
    (16160, 16207, 16206, 'FLYING', 70, 22, 'GOLDEN_CORE', JSON_OBJECT('route', '雷劫试坛'), 1),
    (16161, 16207, 16208, 'FLYING', 60, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '云炉外市'), 1),
    (16162, 16208, 16207, 'FLYING', 60, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '云炉外市'), 1),
    (16163, 16208, 16209, 'FLYING', 50, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '天砧台'), 1),
    (16164, 16209, 16208, 'FLYING', 50, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '天砧台'), 1),
    (16165, 16209, 16210, 'FLYING', 65, 24, 'GOLDEN_CORE', JSON_OBJECT('route', '风雷天门'), 1),
    (16166, 16210, 16209, 'FLYING', 65, 24, 'GOLDEN_CORE', JSON_OBJECT('route', '风雷天门'), 1),
    (16167, 15010, 16301, 'FLYING', 110, 32, 'GOLDEN_CORE', JSON_OBJECT('route', '照影台入星海', 'minRealm', 'GOLDEN_CORE'), 1),
    (16168, 16301, 15010, 'FLYING', 110, 32, 'GOLDEN_CORE', JSON_OBJECT('route', '星海返照影台', 'minRealm', 'GOLDEN_CORE'), 1),
    (16169, 16210, 16301, 'FLYING', 125, 38, 'GOLDEN_CORE', JSON_OBJECT('route', '风雷入星海', 'minRealm', 'GOLDEN_CORE'), 1),
    (16170, 16301, 16210, 'FLYING', 125, 38, 'GOLDEN_CORE', JSON_OBJECT('route', '星海返风雷', 'minRealm', 'GOLDEN_CORE'), 1),
    (16171, 16301, 16302, 'STARWAY', 55, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '星砂外环'), 1),
    (16172, 16302, 16301, 'STARWAY', 55, 18, 'GOLDEN_CORE', JSON_OBJECT('route', '星砂外环'), 1),
    (16173, 16302, 16303, 'STARWAY', 60, 20, 'GOLDEN_CORE', JSON_OBJECT('route', '银砂带'), 1),
    (16174, 16303, 16302, 'STARWAY', 60, 20, 'GOLDEN_CORE', JSON_OBJECT('route', '银砂带'), 1),
    (16175, 16303, 16304, 'STARWAY', 70, 24, 'GOLDEN_CORE', JSON_OBJECT('route', '星鲸骨湾'), 1),
    (16176, 16304, 16303, 'STARWAY', 70, 24, 'GOLDEN_CORE', JSON_OBJECT('route', '星鲸骨湾'), 1),
    (16177, 16304, 16305, 'STARWAY', 75, 26, 'GOLDEN_CORE', JSON_OBJECT('route', '坠星古航路'), 1),
    (16178, 16305, 16304, 'STARWAY', 75, 26, 'GOLDEN_CORE', JSON_OBJECT('route', '坠星古航路'), 1),
    (16179, 16305, 16306, 'STARWAY', 65, 25, 'GOLDEN_CORE', JSON_OBJECT('route', '虚罗盘台'), 1),
    (16180, 16306, 16305, 'STARWAY', 65, 25, 'GOLDEN_CORE', JSON_OBJECT('route', '虚罗盘台'), 1),
    (16181, 16306, 16307, 'STARWAY', 70, 28, 'GOLDEN_CORE', JSON_OBJECT('route', '陨核矿坑'), 1),
    (16182, 16307, 16306, 'STARWAY', 70, 28, 'GOLDEN_CORE', JSON_OBJECT('route', '陨核矿坑'), 1),
    (16183, 16307, 16308, 'STARWAY', 70, 30, 'GOLDEN_CORE', JSON_OBJECT('route', '古星坞'), 1),
    (16184, 16308, 16307, 'STARWAY', 70, 30, 'GOLDEN_CORE', JSON_OBJECT('route', '古星坞'), 1),
    (16185, 16308, 16309, 'STARWAY', 90, 42, 'NASCHANT_SOUL', JSON_OBJECT('route', '天幕关市', 'minRealm', 'NASCHANT_SOUL'), 1),
    (16186, 16309, 16308, 'STARWAY', 90, 42, 'NASCHANT_SOUL', JSON_OBJECT('route', '天幕关市', 'minRealm', 'NASCHANT_SOUL'), 1),
    (16187, 16309, 16310, 'STARWAY', 80, 44, 'NASCHANT_SOUL', JSON_OBJECT('route', '破星门'), 1),
    (16188, 16310, 16309, 'STARWAY', 80, 44, 'NASCHANT_SOUL', JSON_OBJECT('route', '破星门'), 1),
    (16189, 16310, 16311, 'STARWAY', 85, 46, 'NASCHANT_SOUL', JSON_OBJECT('route', '虚潮观星台'), 1),
    (16190, 16311, 16310, 'STARWAY', 85, 46, 'NASCHANT_SOUL', JSON_OBJECT('route', '虚潮观星台'), 1),
    (16191, 16311, 16312, 'STARWAY', 90, 50, 'NASCHANT_SOUL', JSON_OBJECT('route', '冥星航标'), 1),
    (16192, 16312, 16311, 'STARWAY', 90, 50, 'NASCHANT_SOUL', JSON_OBJECT('route', '冥星航标'), 1),
    (16193, 16312, 16401, 'NETHER_FERRY', 140, 68, 'NASCHANT_SOUL', JSON_OBJECT('route', '冥星入幽冥', 'minRealm', 'NASCHANT_SOUL'), 1),
    (16194, 16401, 16312, 'NETHER_FERRY', 140, 68, 'NASCHANT_SOUL', JSON_OBJECT('route', '幽冥返星海', 'minRealm', 'NASCHANT_SOUL'), 1),
    (16195, 16401, 16402, 'NETHER_FERRY', 55, 24, 'GOLDEN_CORE', JSON_OBJECT('route', '鬼雾渡口'), 1),
    (16196, 16402, 16401, 'NETHER_FERRY', 55, 24, 'GOLDEN_CORE', JSON_OBJECT('route', '鬼雾渡口'), 1),
    (16197, 16402, 16403, 'NETHER_FERRY', 75, 38, 'NASCHANT_SOUL', JSON_OBJECT('route', '灰芦沼', 'minRealm', 'NASCHANT_SOUL'), 1),
    (16198, 16403, 16402, 'NETHER_FERRY', 75, 38, 'NASCHANT_SOUL', JSON_OBJECT('route', '灰芦沼', 'minRealm', 'NASCHANT_SOUL'), 1),
    (16199, 16403, 16404, 'NETHER_FERRY', 80, 42, 'NASCHANT_SOUL', JSON_OBJECT('route', '冥河浅濑'), 1),
    (16200, 16404, 16403, 'NETHER_FERRY', 80, 42, 'NASCHANT_SOUL', JSON_OBJECT('route', '冥河浅濑'), 1),
    (16201, 16404, 16405, 'NETHER_FERRY', 85, 46, 'NASCHANT_SOUL', JSON_OBJECT('route', '白骨平原'), 1),
    (16202, 16405, 16404, 'NETHER_FERRY', 85, 46, 'NASCHANT_SOUL', JSON_OBJECT('route', '白骨平原'), 1),
    (16203, 16405, 16406, 'NETHER_FERRY', 90, 50, 'NASCHANT_SOUL', JSON_OBJECT('route', '魂晶矿窟'), 1),
    (16204, 16406, 16405, 'NETHER_FERRY', 90, 50, 'NASCHANT_SOUL', JSON_OBJECT('route', '魂晶矿窟'), 1),
    (16205, 16406, 16407, 'NETHER_FERRY', 95, 54, 'NASCHANT_SOUL', JSON_OBJECT('route', '黄泉城门'), 1),
    (16206, 16407, 16406, 'NETHER_FERRY', 95, 54, 'NASCHANT_SOUL', JSON_OBJECT('route', '黄泉城门'), 1),
    (16207, 16407, 16408, 'NETHER_FERRY', 70, 42, 'NASCHANT_SOUL', JSON_OBJECT('route', '忘川旧市'), 1),
    (16208, 16408, 16407, 'NETHER_FERRY', 70, 42, 'NASCHANT_SOUL', JSON_OBJECT('route', '忘川旧市'), 1),
    (16209, 16408, 16409, 'NETHER_FERRY', 80, 50, 'NASCHANT_SOUL', JSON_OBJECT('route', '藏卷楼'), 1),
    (16210, 16409, 16408, 'NETHER_FERRY', 80, 50, 'NASCHANT_SOUL', JSON_OBJECT('route', '藏卷楼'), 1),
    (16211, 16409, 16410, 'NETHER_FERRY', 105, 72, 'NASCHANT_SOUL', JSON_OBJECT('route', '万魂王庭'), 1),
    (16212, 16410, 16409, 'NETHER_FERRY', 105, 72, 'NASCHANT_SOUL', JSON_OBJECT('route', '万魂王庭'), 1)
ON DUPLICATE KEY UPDATE
    route_type = VALUES(route_type),
    travel_seconds = VALUES(travel_seconds),
    spirit_stone_cost = VALUES(spirit_stone_cost),
    min_realm = VALUES(min_realm),
    unlock_rule_json = VALUES(unlock_rule_json),
    enabled = VALUES(enabled);
