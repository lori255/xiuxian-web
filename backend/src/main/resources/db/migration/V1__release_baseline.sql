-- Release baseline for an empty production database.

-- Generated from db/schema.sql and db/data.sql; contains no registered player/runtime rows.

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

CREATE TABLE IF NOT EXISTS world_tile (
    id BIGINT PRIMARY KEY,
    x INT NOT NULL,
    y INT NOT NULL,
    region_id BIGINT NOT NULL,
    terrain_type VARCHAR(32) NOT NULL,
    spirit_density INT NOT NULL DEFAULT 50,
    risk_level INT NOT NULL DEFAULT 1,
    controlling_sect_id BIGINT NULL,
    discovered_by_player_id BIGINT NULL,
    special_location_type VARCHAR(64) NOT NULL DEFAULT '',
    special_location_code VARCHAR(96) NOT NULL DEFAULT '',
    resource_tags_json JSON NOT NULL,
    encounter_tags_json JSON NOT NULL,
    generated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_world_tile_xy (x, y),
    INDEX idx_world_tile_region (region_id),
    INDEX idx_world_tile_terrain (terrain_type),
    INDEX idx_world_tile_special (special_location_type),
    CONSTRAINT fk_world_tile_region FOREIGN KEY (region_id) REFERENCES map_region(id),
    CONSTRAINT fk_world_tile_controlling_sect FOREIGN KEY (controlling_sect_id) REFERENCES sect(id),
    CONSTRAINT fk_world_tile_discovered_player FOREIGN KEY (discovered_by_player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sect_resource_point (
    id BIGINT PRIMARY KEY,
    sect_id BIGINT NOT NULL,
    tile_id BIGINT NOT NULL,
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
    UNIQUE KEY uk_sect_resource_tile_name (sect_id, tile_id, resource_name),
    INDEX idx_sect_resource_list (sect_id, last_reported_at),
    CONSTRAINT fk_sect_resource_point_sect FOREIGN KEY (sect_id) REFERENCES sect(id),
    CONSTRAINT fk_sect_resource_point_tile FOREIGN KEY (tile_id) REFERENCES world_tile(id),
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
    tile_id BIGINT NULL,
    terrain_type VARCHAR(32) NOT NULL DEFAULT '',
    tile_context_json JSON NULL,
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
    INDEX idx_explore_session_tile (tile_id),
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
    tile_id BIGINT NULL,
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
    INDEX idx_player_event_chain_tile (tile_id, status),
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
        JSON_OBJECT('code', 'BATTLE_READY', 'label', '进入斗法准备', 'risk', 28, 'effect', 'BATTLE', 'routeTarget', '/battle?npc=3005&sourceType=EVENT_CHAIN&sourceName=遗迹剑鸣'),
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
        JSON_OBJECT('code', 'BATTLE_BEAST', 'label', '进入斗法准备', 'risk', 28, 'effect', 'BATTLE', 'routeTarget', '/battle?npc=3004&sourceType=EVENT_CHAIN&sourceName=荒原兽踪'),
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
        JSON_OBJECT('code', 'ENTER_ASH_VAULT', 'label', '前往秘境页', 'risk', 0, 'effect', 'SECRET_REALM', 'routeTarget', '/secret-realm', 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 30)),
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
        JSON_OBJECT('code', 'ENTER_CORE_LIGHT_DAIS', 'label', '前往秘境页', 'risk', 0, 'effect', 'SECRET_REALM', 'routeTarget', '/secret-realm', 'reward', JSON_OBJECT('exp', 180, 'spiritStone', 42)),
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
    entrance_tile_rule_json JSON NOT NULL,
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
    tile_id BIGINT NULL,
    current_step INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    rewards_json JSON NOT NULL,
    expires_at DATETIME NOT NULL,
    completed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_secret_run_active (player_id, status, expires_at),
    INDEX idx_player_secret_run_realm (player_id, realm_code, status),
    INDEX idx_player_secret_run_tile (tile_id, status),
    CONSTRAINT fk_secret_run_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_secret_run_template FOREIGN KEY (realm_code) REFERENCES secret_realm_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_tile_rule_json, entry_cost_json, step_count, drop_table_json, first_clear_reward_json, enabled)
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
    entrance_tile_rule_json = VALUES(entrance_tile_rule_json),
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

CREATE TABLE IF NOT EXISTS player_world_tile (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    tile_id BIGINT NOT NULL,
    fog_level VARCHAR(24) NOT NULL DEFAULT 'UNKNOWN',
    first_discovered_at DATETIME NULL,
    fully_explored_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_world_tile (player_id, tile_id),
    INDEX idx_player_world_tile_player (player_id, fog_level),
    CONSTRAINT fk_player_world_tile_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_world_tile_tile FOREIGN KEY (tile_id) REFERENCES world_tile(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_position (
    player_id BIGINT PRIMARY KEY,
    tile_id BIGINT NOT NULL,
    current_node_id BIGINT NULL,
    destination_node_id BIGINT NULL,
    destination_tile_id BIGINT NULL,
    travel_started_at DATETIME NULL,
    travel_arrive_at DATETIME NULL,
    last_moved_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_position_node (current_node_id),
    INDEX idx_player_position_destination_node (destination_node_id),
    CONSTRAINT fk_player_position_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_position_tile FOREIGN KEY (tile_id) REFERENCES world_tile(id),
    CONSTRAINT fk_player_position_destination_tile FOREIGN KEY (destination_tile_id) REFERENCES world_tile(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS map_node (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    region_id BIGINT NOT NULL,
    anchor_tile_id BIGINT NULL,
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
    INDEX idx_map_node_anchor_tile (anchor_tile_id),
    CONSTRAINT fk_map_node_region FOREIGN KEY (region_id) REFERENCES map_region(id),
    CONSTRAINT fk_map_node_anchor_tile FOREIGN KEY (anchor_tile_id) REFERENCES world_tile(id)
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

INSERT INTO map_node (id, code, region_id, anchor_tile_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, resource_tags_json, encounter_tags_json, unlock_rule_json, description, sort_order, enabled)
VALUES
    (15001, 'QINGYUN_MARKET', 2001, NULL, '青云坊', 'MARKET', '', '东荒', '青云平原', 1, 45, JSON_ARRAY('交易'), JSON_ARRAY(), JSON_OBJECT('default', true), '东荒外围最稳定的散修坊市，适合买卖补给、打听地志和接触委托。', 10, 1),
    (15002, 'OUTER_SECT_HILL_NODE', 2001, NULL, '外门山坡', 'FIELD', '', '东荒', '青云平原', 1, 52, JSON_ARRAY('杂项材料'), JSON_ARRAY(), JSON_OBJECT('default', true), '新入道者常驻足的山坡，残留旧剑痕和基础修行线索。', 20, 1),
    (15003, 'SPIRIT_FIELD_NODE', 2002, NULL, '百草灵田', 'HERB_FIELD', '', '东荒', '青云平原', 2, 72, JSON_ARRAY('灵草', '木系材料'), JSON_ARRAY('灵田守卫'), JSON_OBJECT('default', true), '灵气温和的药田，凝露草、药性情报和宗门资源点都从这里展开。', 30, 1),
    (15004, 'MIST_FOREST_NODE', 2003, NULL, '迷雾林', 'FOREST', '', '东荒', '落日山脉', 4, 64, JSON_ARRAY('灵草', '妖兽材料'), JSON_ARRAY('山林妖兽'), JSON_OBJECT('default', true), '雾气遮蔽神识的林地，适合追踪、采药和验证探索补给。', 40, 1),
    (15005, 'ANCIENT_RUINS_NODE', 2005, NULL, '断碑遗迹', 'RUINS', '', '东荒', '落日山脉', 5, 58, JSON_ARRAY('遗迹残片'), JSON_ARRAY('遗迹剑影'), JSON_OBJECT('intelRequired', false), '残碑下仍有剑鸣回荡，事件链、秘境入口和战斗试炼会在这里交汇。', 50, 1),
    (15006, 'CAVE_ABODE_NODE', 2004, NULL, '临时洞府', 'CAVE', '', '东荒', '青云平原', 0, 60, JSON_ARRAY('洞府灵机'), JSON_ARRAY(), JSON_OBJECT('default', true), '可用于闭关、设施整备和派遣回收的临时洞府。', 60, 1),
    (15007, 'QINGXI_FERRY_NODE', 2006, NULL, '清溪渡口', 'FERRY', '', '东荒', '清溪水路', 3, 62, JSON_ARRAY('水灵贝', '水系材料', '行商线索'), JSON_ARRAY('水泽精怪'), JSON_OBJECT('default', true), '青云坊通往水泽的渡口，行情、护送和水系材料会在这里汇合。', 45, 1),
    (15008, 'BLACKSTONE_MINE_NODE', 2007, NULL, '黑石矿脉', 'MINE', '', '东荒', '落日山脉', 5, 74, JSON_ARRAY('黑铁矿', '炼器材料'), JSON_ARRAY('矿脉守卫'), JSON_OBJECT('default', true), '低阶炼器材料的主要产地，矿卫、塌方和宗门资源点围绕此处展开。', 55, 1),
    (15009, 'FLAME_WASTE_EDGE_NODE', 2008, NULL, '炎荒外缘', 'WASTELAND', '', '东荒', '落日山脉', 6, 66, JSON_ARRAY('炎骨片', '火系材料'), JSON_ARRAY('荒原凶兽', '精英敌人'), JSON_OBJECT('minRealm', 'FOUNDATION'), '筑基修士开始接触的灼热荒地，火骨、清剿和高风险探索在这里递进。', 65, 1),
    (15010, 'CORE_LIGHT_DAIS_NODE', 2005, NULL, '金丹照影台', 'RUINS', 'ANCIENT_RUINS_NODE', '东荒', '落日山脉', 8, 82, JSON_ARRAY('丹光碎片', '金丹材料', '遗迹剑意', '丹纹余痕'), JSON_ARRAY('丹光照影', '金影试压', '丹纹守影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE', 'realmStage', 'earlyCore'), '断碑遗迹深处的金丹照影台，金丹初成者可在此收拢丹光、试压灵威，并把丹光碎片带回炼丹与炼器。', 70, 1)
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

INSERT INTO map_node (id, code, region_id, anchor_tile_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, resource_tags_json, encounter_tags_json, unlock_rule_json, description, sort_order, enabled)
VALUES
    (16001, 'TIDE_SOUND_PORT_NODE', 2101, NULL, '潮音外港', 'PORT', '', '沧澜海洲', '潮音群岛', 3, 66, JSON_ARRAY('潮汐贝', '水系材料', '海商线索'), JSON_ARRAY('海盗散修', '潮汐小妖'), JSON_OBJECT('minRealm', 'QI_REFINING'), '东荒出海后的第一处补给港，适合练气后期接触海洲商路。', 1100, 1),
    (16002, 'BLUE_REED_SHOAL_NODE', 2101, NULL, '青芦浅滩', 'MARSH', '', '沧澜海洲', '潮音群岛', 4, 70, JSON_ARRAY('青芦根', '水灵贝', '潮湿灵草'), JSON_ARRAY('滩涂蟹妖', '水蜥'), JSON_OBJECT('minRealm', 'QI_REFINING'), '潮音群岛边缘的浅滩，灵草产出稳定但涨潮会带来水妖。', 1110, 1),
    (16003, 'MOON_TIDE_COVE_NODE', 2101, NULL, '月潮湾', 'FERRY', '', '沧澜海洲', '潮音群岛', 4, 74, JSON_ARRAY('月潮贝', '潮汐水精', '航线情报'), JSON_ARRAY('夜潮妖鱼', '巡湾鲛卫'), JSON_OBJECT('minRealm', 'QI_REFINING'), '月夜涨潮时灵贝浮上海面，是群岛通往裂海的天然中转湾。', 1120, 1),
    (16004, 'SALT_MIST_MARKET_NODE', 2101, NULL, '盐雾小市', 'MARKET', '', '沧澜海洲', '潮音群岛', 3, 62, JSON_ARRAY('海盐灵晶', '低阶阵盘', '补给'), JSON_ARRAY('走私海修'), JSON_OBJECT('minRealm', 'QI_REFINING'), '雾气遮蔽的临时海市，低阶材料可在此换成航海补给。', 1130, 1),
    (16005, 'CORAL_RIFT_GATE_NODE', 2102, NULL, '珊瑚裂门', 'REEF', '', '沧澜海洲', '珊瑚裂海', 5, 78, JSON_ARRAY('珊瑚骨', '水火珊瑚', '裂海矿屑'), JSON_ARRAY('裂海鲨妖', '珊瑚守卫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '进入裂海的第一道珊瑚断门，筑基修士开始面对深水压制。', 1140, 1),
    (16006, 'DROWNED_BELL_REEF_NODE', 2102, NULL, '沉钟暗礁', 'RUINS', '', '沧澜海洲', '珊瑚裂海', 6, 82, JSON_ARRAY('沉钟铜片', '潮音残纹', '深海矿'), JSON_ARRAY('暗礁灵傀', '溺魂'), JSON_OBJECT('minRealm', 'FOUNDATION'), '海底古钟碎裂成礁，潮音残纹适合制符和阵法推演。', 1150, 1),
    (16007, 'DEEP_CURRENT_MINE_NODE', 2102, NULL, '深流矿眼', 'MINE', '', '沧澜海洲', '珊瑚裂海', 7, 86, JSON_ARRAY('深流玄铁', '海脉晶', '水系炼器材料'), JSON_ARRAY('矿眼海兽', '水压精怪'), JSON_OBJECT('minRealm', 'FOUNDATION'), '海流卷出玄铁矿眼，资源价值高但采掘风险同步上升。', 1160, 1),
    (16008, 'MERFOLK_OUTER_PORT_NODE', 2103, NULL, '鲛人外埠', 'PORT', '', '沧澜海洲', '鲛人商港', 5, 80, JSON_ARRAY('鲛绡', '潮汐契书', '商港情报'), JSON_ARRAY('鲛卫试探', '海商护卫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '鲛人商港的外层交易区，外来修士需用材料和信誉换取通行。', 1170, 1),
    (16009, 'PEARL_LEDGER_HALL_NODE', 2103, NULL, '珠账楼', 'MARKET', '', '沧澜海洲', '鲛人商港', 5, 76, JSON_ARRAY('灵珠账册', '鲛绡', '海贸订单'), JSON_ARRAY('账楼护卫', '契约海灵'), JSON_OBJECT('minRealm', 'FOUNDATION'), '商港定价与求购集中处，适合把海洲材料回流到坊市和副业。', 1180, 1),
    (16010, 'TIDE_KING_SHRINE_NODE', 2103, NULL, '潮王旧祠', 'RUINS', '', '沧澜海洲', '鲛人商港', 7, 88, JSON_ARRAY('潮王残玉', '海祭铭文', '水系金丹材料'), JSON_ARRAY('潮王残影', '深祠守灵'), JSON_OBJECT('minRealm', 'FOUNDATION'), '旧祠深处残留潮王法印，是海洲通往更高阶大洲的门槛。', 1190, 1),
    (16101, 'SNOWPINE_GATE_NODE', 2201, NULL, '雪松关', 'FIELD', '', '北溟雪原', '雪松边境', 5, 72, JSON_ARRAY('寒松脂', '雪线药草', '冰原路引'), JSON_ARRAY('雪狼妖', '寒鸦群'), JSON_OBJECT('minRealm', 'FOUNDATION'), '北溟雪原南侧关口，寒风会压低练气修士的行动能力。', 2100, 1),
    (16102, 'FROST_MOSS_VALLEY_NODE', 2201, NULL, '霜苔谷', 'FOREST', '', '北溟雪原', '雪松边境', 6, 76, JSON_ARRAY('霜苔', '寒脉草', '雪松木'), JSON_ARRAY('霜甲鹿妖', '雪线游魂'), JSON_OBJECT('minRealm', 'FOUNDATION'), '霜苔覆盖的低谷，冰木材料和药草形成稳定采集点。', 2110, 1),
    (16103, 'WHITE_BEAST_HUNTING_GROUND_NODE', 2201, NULL, '白兽猎场', 'BEAST_DEN', '', '北溟雪原', '雪松边境', 7, 74, JSON_ARRAY('白兽骨', '寒皮', '妖丹碎片'), JSON_ARRAY('白熊妖', '雪豹妖', '猎场首领'), JSON_OBJECT('minRealm', 'FOUNDATION'), '北溟外缘的妖兽猎场，适合筑基修士打磨持久战能力。', 2120, 1),
    (16104, 'BLACK_ICE_FERRY_NODE', 2202, NULL, '玄冰渡', 'FERRY', '', '北溟雪原', '玄冰湖', 7, 82, JSON_ARRAY('玄冰片', '寒湖水精', '渡湖情报'), JSON_ARRAY('冰湖水魅', '寒舟守卫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '玄冰湖上的固定渡点，湖面裂隙决定后续路线风险。', 2130, 1),
    (16105, 'MIRROR_ICE_LAKE_NODE', 2202, NULL, '镜冰湖心', 'ICE_FIELD', '', '北溟雪原', '玄冰湖', 8, 88, JSON_ARRAY('镜冰晶', '冰魄露', '寒阵纹'), JSON_ARRAY('镜影妖', '冰魄灵'), JSON_OBJECT('minRealm', 'FOUNDATION'), '湖心冰面映照心神，资源品质提升的同时容易触发幻影战斗。', 2140, 1),
    (16106, 'GLACIER_CRACK_MINE_NODE', 2202, NULL, '冰裂矿脊', 'MINE', '', '北溟雪原', '玄冰湖', 8, 92, JSON_ARRAY('冰裂玄晶', '寒铁', '冰系炼器材料'), JSON_ARRAY('冰脊守卫', '裂隙寒虫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '冰脊下埋着寒铁矿脉，是北溟装备材料的主要来源。', 2150, 1),
    (16107, 'COLD_PALACE_OUTER_WALL_NODE', 2203, NULL, '寒宫外垣', 'RUINS', '', '北溟雪原', '北溟寒宫', 8, 96, JSON_ARRAY('寒宫瓦片', '冰阵残符', '金丹寒材'), JSON_ARRAY('寒宫残傀', '冰阵守影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '寒宫外层残墙仍保留冰阵压力，金丹修士才能稳定破阵。', 2160, 1),
    (16108, 'ICE_SOUL_STELE_NODE', 2203, NULL, '冰魄碑林', 'RUINS', '', '北溟雪原', '北溟寒宫', 9, 101, JSON_ARRAY('冰魄碑砂', '寒魂墨', '冰阵拓本'), JSON_ARRAY('碑林寒魂', '冰魄试炼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '碑林记录寒宫旧法，探索收益偏向制符、阵法和金丹神识。', 2170, 1),
    (16109, 'AURORA_COLD_POOL_NODE', 2203, NULL, '极光寒潭', 'CAVE', '', '北溟雪原', '北溟寒宫', 9, 108, JSON_ARRAY('极光寒水', '寒潭珠', '凝神材料'), JSON_ARRAY('寒潭蛟影', '极光灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '极光照入寒潭后凝成稀有水材，适合金丹后期温养神识。', 2180, 1),
    (16110, 'BEIMING_COLD_MARKET_NODE', 2203, NULL, '北溟寒市', 'MARKET', '', '北溟雪原', '北溟寒宫', 7, 94, JSON_ARRAY('寒市订单', '冰系材料', '高阶补给'), JSON_ARRAY('寒市护法'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '寒宫外形成的高阶小市，冰系资源可在此回流交易。', 2190, 1),
    (16111, 'FROST_STAR_PASS_NODE', 2203, NULL, '霜星关', 'FERRY', '', '北溟雪原', '北溟寒宫', 9, 104, JSON_ARRAY('霜星令', '极北星砂', '跨洲路引'), JSON_ARRAY('霜星守卫', '寒空妖禽'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '北溟通向雷火云陆与星陨航线的高空关隘。', 2200, 1),
    (16201, 'RED_SKY_ASH_PORT_NODE', 2301, NULL, '赤霄灰港', 'PORT', '', '雷火云陆', '赤霄火山', 7, 84, JSON_ARRAY('火山灰晶', '赤焰砂', '火路线索'), JSON_ARRAY('灰翼火鸦', '火脉散修'), JSON_OBJECT('minRealm', 'FOUNDATION'), '雷火云陆南缘的落脚港，灰晶和赤焰砂支撑筑基炼器线。', 3100, 1),
    (16202, 'LAVA_BONE_FIELD_NODE', 2301, NULL, '熔骨原', 'WASTELAND', '', '雷火云陆', '赤霄火山', 8, 88, JSON_ARRAY('熔骨', '火骨片', '赤脉药灰'), JSON_ARRAY('熔骨兽', '火毒虫群'), JSON_OBJECT('minRealm', 'FOUNDATION'), '火山骨原会持续消耗护体灵力，收益偏向火系材料。', 3110, 1),
    (16203, 'EARTHFIRE_FORGE_NODE', 2301, NULL, '地火炉窟', 'VOLCANO', '', '雷火云陆', '赤霄火山', 8, 94, JSON_ARRAY('地火精', '炉心灰晶', '炼器火种'), JSON_ARRAY('炉窟火灵', '熔岩傀儡'), JSON_OBJECT('minRealm', 'FOUNDATION'), '天然地火汇入炉窟，是筑基到金丹过渡装备的重要材料点。', 3120, 1),
    (16204, 'SCARLET_FLAME_RIDGE_NODE', 2301, NULL, '绛焰岭', 'VOLCANO', '', '雷火云陆', '赤霄火山', 9, 98, JSON_ARRAY('绛焰晶', '火脉鳞', '赤霄矿'), JSON_ARRAY('绛焰蜥王', '火岭精英'), JSON_OBJECT('minRealm', 'FOUNDATION'), '火脉最活跃的山岭，精英敌人与稀有矿材同时出现。', 3130, 1),
    (16205, 'THUNDER_EDGE_STEPPE_NODE', 2302, NULL, '雷缘草原', 'THUNDER', '', '雷火云陆', '雷鸣高原', 8, 96, JSON_ARRAY('雷击草', '云铁屑', '雷纹皮'), JSON_ARRAY('雷角犀', '电纹狼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '雷鸣高原边缘草原，金丹修士开始适应持续雷压。', 3140, 1),
    (16206, 'CLOUD_IRON_MINE_NODE', 2302, NULL, '云铁矿台', 'MINE', '', '雷火云陆', '雷鸣高原', 9, 102, JSON_ARRAY('云铁', '雷砂', '高阶炼器材料'), JSON_ARRAY('矿台雷傀', '云铁守兽'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '浮空矿台吸附雷砂，适合打造雷火类金丹装备。', 3150, 1),
    (16207, 'THUNDER_TRIAL_ALTAR_NODE', 2302, NULL, '雷劫试坛', 'THUNDER', '', '雷火云陆', '雷鸣高原', 10, 108, JSON_ARRAY('劫雷残纹', '雷心石', '试炼令'), JSON_ARRAY('劫雷化身', '雷坛守影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '高原中心的试炼坛，风险高但能产出雷法与突破相关线索。', 3160, 1),
    (16208, 'CLOUD_FORGE_OUTER_MARKET_NODE', 2303, NULL, '云炉外市', 'MARKET', '', '雷火云陆', '云炉天市', 7, 94, JSON_ARRAY('云炉订单', '雷火补给', '炼器图样'), JSON_ARRAY('商会护卫'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '云炉天市外层，材料交易、装备委托和跨洲航线在此汇合。', 3170, 1),
    (16209, 'SKY_ANVIL_TERRACE_NODE', 2303, NULL, '天砧台', 'SKY_CITY', '', '雷火云陆', '云炉天市', 9, 106, JSON_ARRAY('天砧碎铁', '云炉火印', '雷火金丹材料'), JSON_ARRAY('天砧炉灵', '云匠试炼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '高空锻台承接雷火，适合金丹修士推进高阶装备线。', 3180, 1),
    (16210, 'STORMLIGHT_GATE_NODE', 2303, NULL, '风雷天门', 'FERRY', '', '雷火云陆', '云炉天市', 10, 112, JSON_ARRAY('风雷令', '天门星砂', '跨洲航标'), JSON_ARRAY('风雷守门人', '天门雷禽'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '通往星陨海的风雷门户，只有稳定金丹灵压才能通过。', 3190, 1),
    (16301, 'STAR_SAND_OUTPOST_NODE', 2401, NULL, '星砂前哨', 'PORT', '', '星陨海', '星砂外环', 8, 104, JSON_ARRAY('星砂', '虚光藻', '星海路引'), JSON_ARRAY('星砂盗修', '虚光小妖'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '星陨海外环前哨，金丹修士在此校准星海航线。', 4100, 1),
    (16302, 'MOON_TIDE_REEF_NODE', 2401, NULL, '月汐礁', 'REEF', '', '星陨海', '星砂外环', 8, 108, JSON_ARRAY('月潮贝', '星潮珊瑚', '月华水精'), JSON_ARRAY('月汐妖鱼', '星礁灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '星月潮汐交汇的礁群，水系与星系材料少量重叠。', 4110, 1),
    (16303, 'SILVER_SAND_BELT_NODE', 2401, NULL, '银砂带', 'STAR_SEA', '', '星陨海', '星砂外环', 9, 112, JSON_ARRAY('银星砂', '星核尘', '虚空药引'), JSON_ARRAY('银砂游灵', '星潮妖'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '外环主资源带，星砂品质稳定但会吸引虚光妖物。', 4120, 1),
    (16304, 'STAR_WHALE_GRAVE_NODE', 2401, NULL, '星鲸骨湾', 'BEAST_DEN', '', '星陨海', '星砂外环', 9, 116, JSON_ARRAY('星鲸骨', '鲸油灵脂', '星海兽材'), JSON_ARRAY('星鲸残魂', '骨湾兽群'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '古星鲸尸骨形成的湾区，是高阶兽材与魂材交错点。', 4130, 1),
    (16305, 'FALLEN_MAST_RUINS_NODE', 2402, NULL, '坠桅遗址', 'RUINS', '', '星陨海', '坠星古航路', 9, 118, JSON_ARRAY('星舟木', '古航图残页', '星盘碎片'), JSON_ARRAY('古舟傀儡', '航路残影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '坠毁星舟的外层遗址，可追溯古航线和星盘材料。', 4140, 1),
    (16306, 'VOID_COMPASS_PLATFORM_NODE', 2402, NULL, '虚罗盘台', 'RUINS', '', '星陨海', '坠星古航路', 10, 122, JSON_ARRAY('虚罗盘碎片', '空间纹', '高阶阵材'), JSON_ARRAY('罗盘守影', '虚空裂灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '古航路的定位台仍在转动，空间材料和虚空敌人都会在此出现。', 4150, 1),
    (16307, 'METEOR_CORE_MINE_NODE', 2402, NULL, '陨核矿坑', 'MINE', '', '星陨海', '坠星古航路', 10, 128, JSON_ARRAY('陨核碎片', '星铁', '金丹后期炼器材料'), JSON_ARRAY('陨核守兽', '星铁傀儡'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '坠星核心砸出的矿坑，产出质量高且战斗强度稳定上升。', 4160, 1),
    (16308, 'ANCIENT_STAR_DOCK_NODE', 2402, NULL, '古星坞', 'PORT', '', '星陨海', '坠星古航路', 10, 124, JSON_ARRAY('星坞订单', '古舟零件', '跨界补给'), JSON_ARRAY('星坞护卫', '失控舟灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '古代星舟停靠坞，修复航标后才能触达天幕星门。', 4170, 1),
    (16309, 'SKY_VEIL_GATE_MARKET_NODE', 2403, NULL, '天幕关市', 'MARKET', '', '星陨海', '天幕星门', 9, 120, JSON_ARRAY('星门路引', '虚空补给', '高阶订单'), JSON_ARRAY('关市巡修'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '星门外层关市，元婴航线、星门令和幽冥渡资在此定价。', 4180, 1),
    (16310, 'BROKEN_STAR_GATE_NODE', 2403, NULL, '破星门', 'VOID_RIFT', '', '星陨海', '天幕星门', 11, 134, JSON_ARRAY('星门碎晶', '虚空裂片', '元婴空间材料'), JSON_ARRAY('星门裂影', '虚空兽'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '破损星门仍能短暂打开虚空裂隙，非元婴修士难以承受。', 4190, 1),
    (16311, 'VOID_TIDE_OBSERVATORY_NODE', 2403, NULL, '虚潮观星台', 'SKY_CITY', '', '星陨海', '天幕星门', 11, 138, JSON_ARRAY('虚潮星图', '观星玉', '空间阵图'), JSON_ARRAY('观星残魂', '虚潮灵'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '观星台记录虚潮涨落，是进入幽冥边境前的关键情报点。', 4200, 1),
    (16312, 'NETHER_STAR_BEACON_NODE', 2403, NULL, '冥星航标', 'FERRY', '', '星陨海', '天幕星门', 12, 140, JSON_ARRAY('冥星灯芯', '跨界航标', '魂灯材料'), JSON_ARRAY('冥星守影', '虚空渡灵'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '星门深处的幽冥航标，指向鬼雾渡口。', 4210, 1),
    (16401, 'GHOST_MIST_OUTER_FERRY_NODE', 2501, NULL, '鬼雾外渡', 'FERRY', '', '幽冥边境', '鬼雾渡口', 10, 118, JSON_ARRAY('魂灯芯', '鬼雾露', '阴路文书'), JSON_ARRAY('鬼雾船夫', '阴风小鬼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '幽冥边境外侧渡点，金丹修士可短暂停留但难以深入。', 5100, 1),
    (16402, 'SOUL_LAMP_WHARF_NODE', 2501, NULL, '魂灯栈桥', 'PORT', '', '幽冥边境', '鬼雾渡口', 10, 122, JSON_ARRAY('魂灯油', '阴木板', '渡口契书'), JSON_ARRAY('魂灯守卫', '无面渡客'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '魂灯照亮的栈桥，渡资、阴材和幽冥委托在此汇合。', 5110, 1),
    (16403, 'ASH_REED_MARSH_NODE', 2501, NULL, '灰芦沼', 'MARSH', '', '幽冥边境', '鬼雾渡口', 11, 126, JSON_ARRAY('灰芦根', '阴湿药草', '魂泥'), JSON_ARRAY('沼泽阴灵', '灰芦鬼虫'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '鬼雾内侧的灰芦沼，资源带有强烈阴性反噬。', 5120, 1),
    (16404, 'NETHER_RIVER_SHOAL_NODE', 2502, NULL, '冥河浅濑', 'ABYSS', '', '幽冥边境', '冥河骨原', 11, 132, JSON_ARRAY('冥河砂', '魂晶碎片', '阴水精'), JSON_ARRAY('冥河鱼妖', '浅濑幽魂'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '冥河冲刷出的浅濑，是元婴修士开始稳定收集魂晶的地点。', 5130, 1),
    (16405, 'WHITE_BONE_PLAIN_NODE', 2502, NULL, '白骨平原', 'BEAST_DEN', '', '幽冥边境', '冥河骨原', 12, 136, JSON_ARRAY('白骨玉', '冥兽骨', '魂火残渣'), JSON_ARRAY('白骨冥兽', '骨原巡影'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '骨原上冥兽频繁出没，战斗收益高且失败代价大。', 5140, 1),
    (16406, 'SOUL_CRYSTAL_MINE_NODE', 2502, NULL, '魂晶矿窟', 'MINE', '', '幽冥边境', '冥河骨原', 12, 142, JSON_ARRAY('魂晶', '黑骨矿', '元婴炼器材料'), JSON_ARRAY('魂晶矿灵', '黑骨傀儡'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '冥河下层矿窟，魂晶是元婴装备和阵法的重要材料。', 5150, 1),
    (16407, 'YELLOW_SPRING_GATE_NODE', 2503, NULL, '黄泉城门', 'NECROPOLIS', '', '幽冥边境', '黄泉旧都', 13, 146, JSON_ARRAY('旧都砖', '命灯灰', '阴司令牌'), JSON_ARRAY('黄泉门卒', '旧都阴兵'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '旧都城门仍有阴兵巡逻，是进入核心区的第一道试炼。', 5160, 1),
    (16408, 'FORGOTTEN_MARKET_NODE', 2503, NULL, '忘川旧市', 'MARKET', '', '幽冥边境', '黄泉旧都', 12, 138, JSON_ARRAY('忘川契书', '阴司订单', '高阶魂材'), JSON_ARRAY('旧市牙人', '契约鬼商'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '旧都残存的阴市，魂材交易与高阶委托同时出现。', 5170, 1),
    (16409, 'UNDERWORLD_ARCHIVE_NODE', 2503, NULL, '阴司藏卷楼', 'RUINS', '', '幽冥边境', '黄泉旧都', 13, 150, JSON_ARRAY('阴司遗卷', '判词残页', '魂契墨'), JSON_ARRAY('藏卷书灵', '判官残影'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '藏卷楼保存旧都法度残页，偏向神识、阵法和剧情线索。', 5180, 1),
    (16410, 'KING_OF_GHOSTS_TERRACE_NODE', 2503, NULL, '万魂王庭', 'ABYSS', '', '幽冥边境', '黄泉旧都', 14, 158, JSON_ARRAY('万魂玉', '王庭残印', '元婴突破线索'), JSON_ARRAY('万魂王影', '旧都精英'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '旧都最深处的王庭残台，是当前地图最高风险与最高收益节点。', 5190, 1)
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

INSERT INTO skill (id, code, name, type, path_type, element, damage, mp_cost, cooldown, realm_required, passive_effect_json, upgrade_cost_json, enabled, description)
VALUES
    (1001, 'BASIC_SWORD_QI', '基础剑气', 'ATTACK', 'COMBAT', 'METAL', 32, 8, 1, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 0, 'learnSpiritStone', 0, 'upgradeExpBase', 80, 'upgradeSpiritStoneBase', 20), 1, '凝气成刃，适合练气期修士反复打磨。'),
    (1002, 'WOOD_HEALING', '青木回春', 'SUPPORT', 'HEAL', 'WOOD', -26, 12, 3, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 0, 'learnSpiritStone', 0, 'upgradeExpBase', 90, 'upgradeSpiritStoneBase', 24), 1, '引青木生机修复伤势。'),
    (1003, 'FIRE_BURST', '烈火诀', 'ATTACK', 'COMBAT', 'FIRE', 46, 16, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 160, 'learnSpiritStone', 40, 'upgradeExpBase', 110, 'upgradeSpiritStoneBase', 28), 1, '爆发火行灵力，造成更高伤害。'),
    (1004, 'WATER_SHIELD', '水幕护身', 'DEFENSE', 'DEFENSE', 'WATER', 0, 14, 3, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 150, 'learnSpiritStone', 38, 'upgradeExpBase', 100, 'upgradeSpiritStoneBase', 26), 1, '以水幕卸力，短时间提升防御。'),
    (1005, 'THUNDER_STRIKE', '掌心雷', 'ATTACK', 'COMBAT', 'THUNDER', 68, 28, 3, 'FOUNDATION', JSON_OBJECT(), JSON_OBJECT('learnExp', 360, 'learnSpiritStone', 90, 'upgradeExpBase', 160, 'upgradeSpiritStoneBase', 45), 1, '筑基后可稳定引雷攻敌。'),
    (1006, 'GOLDEN_CORE_PRESSURE', '金丹威压', 'CONTROL', 'COMBAT', 'METAL', 52, 34, 4, 'GOLDEN_CORE', JSON_OBJECT(), JSON_OBJECT('learnExp', 720, 'learnSpiritStone', 180, 'upgradeExpBase', 260, 'upgradeSpiritStoneBase', 70), 1, '以金丹灵压压制低阶修士。'),
    (1007, 'BASIC_CLAW', '撕咬', 'ATTACK', 'BEAST', 'BEAST', 24, 0, 1, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT(), 1, '低阶妖兽的本能攻击。'),
    (1008, 'EARTH_GUARD', '厚土守势', 'DEFENSE', 'DEFENSE', 'EARTH', 0, 10, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 130, 'learnSpiritStone', 32, 'upgradeExpBase', 95, 'upgradeSpiritStoneBase', 24), 1, '以土行灵力稳住下盘，适合面对高爆发敌人时护住经脉。'),
    (1009, 'VINE_BINDING', '缠藤术', 'CONTROL', 'COMBAT', 'WOOD', 38, 14, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 170, 'learnSpiritStone', 42, 'upgradeExpBase', 112, 'upgradeSpiritStoneBase', 30), 1, '借草木灵机牵制敌身，伤害不高但施展稳定。'),
    (1010, 'WIND_CUT', '流风刃', 'ATTACK', 'COMBAT', 'WIND', 54, 20, 2, 'FOUNDATION', JSON_OBJECT(), JSON_OBJECT('learnExp', 300, 'learnSpiritStone', 76, 'upgradeExpBase', 150, 'upgradeSpiritStoneBase', 40), 1, '筑基后可凝风成刃，适合对付行动敏捷的敌人。'),
    (1011, 'QINGMU_BREATHING', '青木吐纳诀', 'PASSIVE', 'TUNA', 'WOOD', 0, 0, 0, 'QI_REFINING', JSON_OBJECT('cultivationRatePercent', 4, 'mp', 4), JSON_OBJECT('learnExp', 180, 'learnSpiritStone', 45, 'upgradeExpBase', 120, 'upgradeSpiritStoneBase', 30), 1, '以青木生机调和吐纳，装配后提升闭关收益与灵力上限。'),
    (1012, 'BODY_FORGING_ART', '锻体诀', 'PASSIVE', 'BODY', 'EARTH', 0, 0, 0, 'QI_REFINING', JSON_OBJECT('hp', 10, 'defense', 1), JSON_OBJECT('learnExp', 200, 'learnSpiritStone', 50, 'upgradeExpBase', 130, 'upgradeSpiritStoneBase', 34), 1, '以灵气锤炼筋骨，装配后提升气血、防御与战力评分。'),
    (1013, 'MIND_STILL_MANTRA', '守心诀', 'PASSIVE', 'MIND', 'WATER', 0, 0, 0, 'QI_REFINING', JSON_OBJECT('mp', 8, 'defense', 1), JSON_OBJECT('learnExp', 220, 'learnSpiritStone', 55, 'upgradeExpBase', 135, 'upgradeSpiritStoneBase', 36), 1, '收束心神、压住杂念，适合探索高风险区域前装配。'),
    (1014, 'WATER_NEEDLE', '水针术', 'ATTACK', 'COMBAT', 'WATER', 42, 14, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 190, 'learnSpiritStone', 48, 'upgradeExpBase', 118, 'upgradeSpiritStoneBase', 32), 1, '将水灵压成细针，适合在渡口、水泽和湿地战斗中稳定破防。'),
    (1015, 'CRACK_STONE_STRIKE', '裂石击', 'ATTACK', 'COMBAT', 'EARTH', 50, 18, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 240, 'learnSpiritStone', 62, 'upgradeExpBase', 138, 'upgradeSpiritStoneBase', 38), 1, '以土行灵力震开护体气机，常见于矿脉守卫与体修过渡招式。'),
    (1016, 'EMBER_BLADE', '烬火刃', 'ATTACK', 'COMBAT', 'FIRE', 78, 30, 3, 'FOUNDATION', JSON_OBJECT(), JSON_OBJECT('learnExp', 420, 'learnSpiritStone', 105, 'upgradeExpBase', 175, 'upgradeSpiritStoneBase', 50), 1, '将炎荒余烬压入短刃，适合筑基初期处理火骨妖物。'),
    (1017, 'ASH_BODY_GUARD', '灰骨护身', 'DEFENSE', 'BODY', 'EARTH', 0, 24, 3, 'FOUNDATION', JSON_OBJECT('hp', 14, 'defense', 2), JSON_OBJECT('learnExp', 460, 'learnSpiritStone', 118, 'upgradeExpBase', 185, 'upgradeSpiritStoneBase', 54), 1, '以骨灰和土行灵力护住经脉，能缓冲炎荒热砂与兽骨冲撞。'),
    (1018, 'CORE_PATTERN_GUARD', '丹纹护身', 'DEFENSE', 'DEFENSE', 'METAL', 0, 38, 4, 'GOLDEN_CORE', JSON_OBJECT('mp', 6, 'defense', 2), JSON_OBJECT('learnExp', 760, 'learnSpiritStone', 190, 'upgradeExpBase', 270, 'upgradeSpiritStoneBase', 76), 1, '以照影丹纹护住金丹回潮，适合在金丹期斗法中抵住高压爆发。'),
    (1019, 'CORE_PATTERN_REFLOW', '丹纹回息', 'PASSIVE', 'TUNA', 'METAL', 0, 0, 0, 'GOLDEN_CORE', JSON_OBJECT('mp', 12, 'defense', 2, 'exploreRiskReduction', 2), JSON_OBJECT('learnExp', 820, 'learnSpiritStone', 205, 'upgradeExpBase', 285, 'upgradeSpiritStoneBase', 82), 1, '以定佩巡纹后的回压痕路反照金丹气机，装配后提升灵力、防御，并小幅降低探索风险。')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    path_type = VALUES(path_type),
    element = VALUES(element),
    damage = VALUES(damage),
    mp_cost = VALUES(mp_cost),
    cooldown = VALUES(cooldown),
    realm_required = VALUES(realm_required),
    passive_effect_json = VALUES(passive_effect_json),
    upgrade_cost_json = VALUES(upgrade_cost_json),
    enabled = VALUES(enabled),
    description = VALUES(description);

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

INSERT INTO world_state_template (id, code, name, summary, modifier_json, weight, enabled)
VALUES
    (2101, 'AURA_TIDE', '灵气潮汐', '天地灵气顺行，闭关吐纳更易形成周天。', JSON_OBJECT('cultivationRateMultiplier', 1.12, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.00, 'explorationRiskMultiplier', 0.95, 'rareDropChanceMultiplier', 1.00), 3, 1),
    (2102, 'BEAST_RESTLESS', '妖兽躁动', '山野妖气翻涌，战斗收益略有提升，外出需更谨慎。', JSON_OBJECT('cultivationRateMultiplier', 0.98, 'battleRewardMultiplier', 1.12, 'explorationRewardMultiplier', 1.00, 'explorationRiskMultiplier', 1.15, 'rareDropChanceMultiplier', 1.18), 2, 1),
    (2103, 'MARKET_BOOM', '坊市繁荣', '行商往来频繁，探索时更容易遇到有价值的线索。', JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.10, 'explorationRiskMultiplier', 0.90, 'rareDropChanceMultiplier', 1.05), 2, 1),
    (2104, 'SECRET_REALM_GLOW', '秘境显化', '远处古碑微光不散，探索机缘比往日更活跃。', JSON_OBJECT('cultivationRateMultiplier', 1.03, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.15, 'explorationRiskMultiplier', 0.85, 'rareDropChanceMultiplier', 1.30), 1, 1),
    (2105, 'CALM_SKY', '天象平稳', '今日天地气机平顺，适合按部就班修行。', JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.00, 'explorationRiskMultiplier', 1.00, 'rareDropChanceMultiplier', 1.00), 3, 1),
    (2106, 'ALCHEMY_WARMTH', '丹炉余温', '宗门丹炉余温未散，采药与炼丹相关机缘更容易串联。', JSON_OBJECT('cultivationRateMultiplier', 1.02, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.08, 'explorationRiskMultiplier', 0.94, 'rareDropChanceMultiplier', 1.08), 2, 1),
    (2107, 'VEIN_RESONANCE', '地脉震鸣', '矿脉深处灵机震动，资源点与精英敌踪都比平日活跃。', JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.06, 'explorationRewardMultiplier', 1.06, 'explorationRiskMultiplier', 1.08, 'rareDropChanceMultiplier', 1.14), 2, 1),
    (2108, 'CORE_LIGHT_RIPPLE', '丹光回澜', '断碑遗迹深处丹光回澜，金丹照影台周边线索更容易显露。', JSON_OBJECT('cultivationRateMultiplier', 1.04, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.10, 'explorationRiskMultiplier', 0.92, 'rareDropChanceMultiplier', 1.18), 1, 1),
    (2109, 'CORE_PATTERN_TIDE', '丹纹回潮', '断碑遗迹的丹纹余痕随潮灵墨气回涌，金丹修士在照影台周边探索更易稳住回压。', JSON_OBJECT('cultivationRateMultiplier', 1.03, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.08, 'explorationRiskMultiplier', 0.90, 'rareDropChanceMultiplier', 1.12), 1, 1),
    (2110, 'MINE_TRIAL_LEDGER_WIND', '试剑账风', '矿槽试剑卷宗在坊市和宗门间流转，黑铁矿、遗迹剑片等筑基材料的去向更容易摸清。', JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.07, 'explorationRiskMultiplier', 0.94, 'rareDropChanceMultiplier', 1.10), 1, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    summary = VALUES(summary),
    modifier_json = VALUES(modifier_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds)
VALUES
    (
        3001,
        'WILD_WOLF_DEMON',
        '灰鬃狼妖',
        'MONSTER',
        'QI_REFINING',
        2,
        95,
        30,
        16,
        5,
        JSON_ARRAY('BASIC_CLAW'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'enemy_hp_lt_30', 'action', 'BASIC_CLAW'), JSON_OBJECT('when', 'default', 'action', 'BASIC_CLAW'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 5, 'max', 15), JSON_OBJECT('item', 'wolf_fang', 'chance', 0.25), JSON_OBJECT('item', 'IRONWOOD_SWORD', 'chance', 0.12)),
        '迷雾林边缘最常见的低阶妖兽，成群时会围猎落单外门弟子。',
        '灰鬃狼妖伏低身形，喉间挤出低吼。',
        '狼妖夹尾退入草丛，地上只剩几枚断牙。',
        '狼妖撕开你的护体灵光，山林里回荡着短促嚎声。',
        180
    ),
    (
        3002,
        'HERB_GUARDIAN',
        '守药灵傀',
        'GUARDIAN',
        'QI_REFINING',
        5,
        160,
        70,
        22,
        12,
        JSON_ARRAY('BASIC_SWORD_QI', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_40', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_herb', 'chance', 0.45), JSON_OBJECT('item', 'SPIRIT_VINE_ROBE', 'chance', 0.16), JSON_OBJECT('item', 'spirit_stone', 'min', 18, 'max', 36)),
        '灵田阵法凝成的护药傀儡，只认宗门令符，不认路过修士。',
        '守药灵傀抬起木剑，藤甲纹路一点点亮起。',
        '傀儡胸口阵纹黯淡，散落出几株被护住的灵草。',
        '灵傀木剑点地，阵光逼得你退出灵田。',
        600
    ),
    (
        3003,
        'ROGUE_CULTIVATOR',
        '散修劫客',
        'ELITE',
        'FOUNDATION',
        1,
        260,
        120,
        34,
        18,
        JSON_ARRAY('FIRE_BURST', 'WOOD_HEALING', 'THUNDER_STRIKE'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_35', 'action', 'WOOD_HEALING'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'THUNDER_STRIKE'), JSON_OBJECT('when', 'default', 'action', 'FIRE_BURST'))),
        JSON_ARRAY(JSON_OBJECT('item', 'foundation_manual_page', 'chance', 0.18), JSON_OBJECT('item', 'MIST_JADE_CHARM', 'chance', 0.12), JSON_OBJECT('item', 'spirit_stone', 'min', 60, 'max', 120)),
        '常年徘徊在遗迹外的散修，熟悉阴招，也懂得见势不妙便遁走。',
        '散修劫客掂了掂符箓，笑道：道友储物袋看着颇沉。',
        '劫客吐出半口血雾，借符火遮眼遁入残墙。',
        '劫客收起你的灵石，留下一句下次记得绕路。',
        1800
    ),
    (
        3004,
        'STONE_SKIN_BOAR',
        '石皮山豕',
        'MONSTER',
        'QI_REFINING',
        4,
        180,
        25,
        20,
        16,
        JSON_ARRAY('BASIC_CLAW'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'default', 'action', 'BASIC_CLAW'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 12, 'max', 28), JSON_OBJECT('item', 'BONE_TEMPERING_POWDER', 'chance', 0.18), JSON_OBJECT('item', 'STONE_SKIN_BOOTS', 'chance', 0.12)),
        '吞食矿渣和灵根长大的山豕，皮甲粗厚，常把灵田拱得一片狼藉。',
        '石皮山豕踏碎土埂，鼻端喷出灰白热气。',
        '山豕轰然倒地，背上的石皮裂出细密纹路。',
        '山豕撞开你的架势，把你顶出数丈之外。',
        420
    ),
    (
        3005,
        'RUIN_SWORD_SHADE',
        '遗迹剑影',
        'ELITE',
        'FOUNDATION',
        3,
        320,
        160,
        42,
        22,
        JSON_ARRAY('BASIC_SWORD_QI', 'THUNDER_STRIKE', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'THUNDER_STRIKE'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
        JSON_ARRAY(JSON_OBJECT('item', 'RUIN_SWORD_FRAGMENT', 'chance', 0.28), JSON_OBJECT('item', 'RUIN_EDGE_SWORD', 'chance', 0.14), JSON_OBJECT('item', 'spirit_stone', 'min', 90, 'max', 160)),
        '上古剑修残念附在断碑之上，只有踏入遗迹深处的人才会惊醒它。',
        '遗迹剑影从碑痕中浮现，残剑遥遥指向你的眉心。',
        '剑影碎成一线冷光，没入断碑深处。',
        '剑影收势归碑，你的护身灵光被斩出一道长痕。',
        1800
    ),
    (
        3006,
        'REEF_SHELL_SPIRIT',
        '礁壳水魅',
        'MONSTER',
        'QI_REFINING',
        3,
        120,
        55,
        18,
        8,
        JSON_ARRAY('VINE_BINDING', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'default', 'action', 'VINE_BINDING'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 10, 'max', 24), JSON_OBJECT('item', 'WATER_SPIRIT_SHELL', 'chance', 0.32), JSON_OBJECT('item', 'STREAM_CLOUD_BOOTS', 'chance', 0.10)),
        '清溪渡口附近的水泽精怪，常在船桩和礁石间偷吸灵贝精华。',
        '礁壳水魅攀上湿滑木桩，壳纹里泛起细碎水光。',
        '水魅缩回礁壳，几枚灵贝从缝隙里滚落。',
        '水魅卷起水线缠住脚踝，把你拖离渡口浅滩。',
        360
    ),
    (
        3007,
        'BLACKSTONE_MINE_GUARD',
        '黑石矿卫',
        'GUARDIAN',
        'QI_REFINING',
        6,
        210,
        80,
        26,
        18,
        JSON_ARRAY('EARTH_GUARD', 'BASIC_SWORD_QI'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_50', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 26, 'max', 52), JSON_OBJECT('item', 'BLACK_IRON_ORE', 'chance', 0.42), JSON_OBJECT('item', 'BLACK_IRON_AXE', 'chance', 0.13)),
        '矿脉旧阵凝成的粗重守卫，会把误入矿道的人当作盗采者。',
        '黑石矿卫拖着矿镐踏出阴影，土黄色阵纹沿着石甲亮起。',
        '矿卫石甲崩落，露出几块温热黑铁矿。',
        '矿卫一镐砸碎地面，震得你气血翻涌。',
        900
    ),
    (
        3008,
        'FLAME_BONE_BEAST',
        '炎骨兽',
        'ELITE',
        'FOUNDATION',
        2,
        300,
        110,
        38,
        20,
        JSON_ARRAY('FIRE_BURST', 'EARTH_GUARD', 'WIND_CUT'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_40', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'WIND_CUT'), JSON_OBJECT('when', 'default', 'action', 'FIRE_BURST'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 72, 'max', 130), JSON_OBJECT('item', 'FIRE_BONE_CHIP', 'chance', 0.36), JSON_OBJECT('item', 'FLAME_BONE_ARMOR', 'chance', 0.10)),
        '炎荒外缘的筑基凶兽，骨缝中残留火灵，适合作为宗门清剿目标。',
        '炎骨兽从热浪后方现身，骨刺上燃着暗红火星。',
        '炎骨兽倒伏在焦土上，骨缝火光逐渐熄灭。',
        '炎骨兽踏碎焦土，火浪逼得你连退数步。',
        1500
    ),
    (
        3009,
        'TIDE_BOAT_RAIDER',
        '潮舟劫修',
        'ELITE',
        'QI_REFINING',
        5,
        175,
        85,
        25,
        11,
        JSON_ARRAY('WATER_NEEDLE', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'default', 'action', 'WATER_NEEDLE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 20, 'max', 45), JSON_OBJECT('item', 'BRINE_SPIRIT_INK', 'chance', 0.30), JSON_OBJECT('item', 'WATER_SPIRIT_SHELL', 'chance', 0.28)),
        '清溪水路上的低阶劫修，专挑载着药篓和矿样的小舟下手。',
        '潮舟劫修踏着湿木板逼近，袖中水针已经凝成一线。',
        '劫修被水浪拍回船舱，散落出几瓶咸灵墨。',
        '劫修借潮势逼退你，拖着小舟没入雾湾。',
        720
    ),
    (
        3010,
        'VEIN_STONE_STALKER',
        '脉石潜伏者',
        'GUARDIAN',
        'QI_REFINING',
        7,
        240,
        90,
        30,
        20,
        JSON_ARRAY('CRACK_STONE_STRIKE', 'EARTH_GUARD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'default', 'action', 'CRACK_STONE_STRIKE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 35, 'max', 70), JSON_OBJECT('item', 'IRON_VEIN_CORE', 'chance', 0.22), JSON_OBJECT('item', 'BLACK_IRON_ORE', 'chance', 0.40), JSON_OBJECT('item', 'VEIN_GUARD_BRACER', 'chance', 0.08)),
        '矿脉深处被地气养出的石质灵物，会沿着脉纹伏击惊动矿心的人。',
        '脉石潜伏者从矿壁里剥落出来，掌心裂纹亮起暗金光。',
        '潜伏者碎成一地石屑，核心里还残留温热地气。',
        '裂石劲穿过护体灵光，震得你脚下矿砂四散。',
        1200
    ),
    (
        3011,
        'ASH_BONE_HUNTER',
        '灰骨猎修',
        'ELITE',
        'FOUNDATION',
        2,
        335,
        130,
        42,
        21,
        JSON_ARRAY('EMBER_BLADE', 'WIND_CUT'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'enemy_has_shield', 'action', 'WIND_CUT'), JSON_OBJECT('when', 'default', 'action', 'EMBER_BLADE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 85, 'max', 150), JSON_OBJECT('item', 'ASH_BONE_DUST', 'chance', 0.34), JSON_OBJECT('item', 'FIRE_BONE_CHIP', 'chance', 0.28), JSON_OBJECT('item', 'EMBER_EDGE_RING', 'chance', 0.08)),
        '常在炎荒外缘捡拾兽骨的散修，懂得用灰烬遮蔽身形后突袭过路修士。',
        '灰骨猎修从热砂后抬起头，刀背上挂着半截焦骨。',
        '猎修的灰袍被火刃割裂，怀中骨灰散了一地。',
        '猎修一刀压住你的护体灵光，热砂顺势灌入伤口。',
        1320
    ),
    (
        3012,
        'SCORCHED_BONE_SENTINEL',
        '焦骨巡卫',
        'GUARDIAN',
        'FOUNDATION',
        3,
        390,
        120,
        40,
        27,
        JSON_ARRAY('ASH_BODY_GUARD', 'FIRE_BURST'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'ASH_BODY_GUARD'), JSON_OBJECT('when', 'default', 'action', 'FIRE_BURST'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 95, 'max', 165), JSON_OBJECT('item', 'SCORCHED_BONE_PLATE', 'chance', 0.26), JSON_OBJECT('item', 'FIRE_CALM_POWDER', 'chance', 0.18), JSON_OBJECT('item', 'CHARRED_BONE_ARMGUARD', 'chance', 0.10)),
        '旧日巡营阵旗吸附火骨后形成的巡卫，会沿着残旗标记守住炎荒边界。',
        '焦骨巡卫从断旗阴影里站起，胸口骨板亮出暗红阵纹。',
        '巡卫胸前骨板裂开，残旗火星随风熄灭。',
        '焦骨巡卫举臂挡下攻势，反震的热浪逼得你后退。',
        1560
    ),
    (
        3013,
        'CORE_LIGHT_SHADE',
        '丹光照影',
        'ELITE',
        'GOLDEN_CORE',
        1,
        520,
        210,
        58,
        32,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'BASIC_SWORD_QI', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'GOLDEN_CORE_PRESSURE'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 145, 'max', 230), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.26), JSON_OBJECT('item', 'CORE_PRESSURE_PILL', 'chance', 0.08)),
        '金丹照影台附近偶尔凝出的灵压残影，会照见修士金丹初成时的破绽。',
        '丹光照影在断碑前凝成半身金影，周围碎光像细雨般落下。',
        '金影散作一圈丹光碎屑，碑面上的灵压也随之平复。',
        '照影压下金丹灵威，你的护体灵光被逼得层层内缩。',
        2100
    ),
    (
        3014,
        'CORE_PATTERN_WARDEN',
        '丹纹守影',
        'GUARDIAN',
        'GOLDEN_CORE',
        1,
        560,
        230,
        55,
        38,
        JSON_ARRAY('CORE_PATTERN_GUARD', 'GOLDEN_CORE_PRESSURE', 'BASIC_SWORD_QI'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_55', 'action', 'CORE_PATTERN_GUARD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'GOLDEN_CORE_PRESSURE'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 160, 'max', 245), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.30), JSON_OBJECT('item', 'BRINE_SPIRIT_INK', 'chance', 0.22), JSON_OBJECT('item', 'CORE_PATTERN_TALISMAN', 'chance', 0.05)),
        '照影台丹纹反复摹刻后凝出的守影，比丹光照影更擅长以护身纹路拖慢攻势。',
        '丹纹守影抬起半透明手臂，细密金纹在身前一圈圈扣合。',
        '守影身上的丹纹断成碎光，余下几缕潮墨气息散入石缝。',
        '丹纹守影借护身纹路挡住攻势，反压的金丹灵压逼得你气息一滞。',
        2400
    ),
    (
        3015,
        'MINE_SWORD_TRIAL_SHADE',
        '矿槽试剑影',
        'GUARDIAN',
        'FOUNDATION',
        2,
        285,
        120,
        36,
        19,
        JSON_ARRAY('BASIC_SWORD_QI', 'CRACK_STONE_STRIKE', 'EARTH_GUARD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'CRACK_STONE_STRIKE'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 62, 'max', 115), JSON_OBJECT('item', 'BLACK_IRON_ORE', 'chance', 0.38), JSON_OBJECT('item', 'RUIN_SWORD_FRAGMENT', 'chance', 0.22), JSON_OBJECT('item', 'IRON_VEIN_CORE', 'chance', 0.08)),
        '黑石矿脉旧剑槽中沉下的短促剑影，会以矿气压住剑锋，检验新成的筑基剑器是否稳得住锋意。',
        '矿槽试剑影从矿壁剑痕里抽出半截暗锋，石屑沿着剑脊簌簌落下。',
        '试剑影被温锋剑意压回矿槽，裂缝里露出几枚温热黑铁矿。',
        '试剑影借矿气一压，你的剑锋偏开半寸，被迫退到矿道入口。',
        1500
    )
ON DUPLICATE KEY UPDATE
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

INSERT INTO npc_spawn (id, template_id, region_id, max_count, respawn_seconds)
VALUES
    (4001, 3001, 2002, 8, 180),
    (4002, 3001, 2003, 12, 160),
    (4003, 3002, 2003, 3, 600),
    (4004, 3003, 2005, 2, 1800),
    (4005, 3004, 2002, 4, 420),
    (4006, 3005, 2005, 1, 1800),
    (4007, 3006, 2006, 5, 360),
    (4008, 3007, 2007, 3, 900),
    (4009, 3008, 2008, 2, 1500),
    (4010, 3009, 2006, 3, 720),
    (4011, 3010, 2007, 2, 1200),
    (4012, 3011, 2008, 2, 1320),
    (4013, 3012, 2008, 1, 1560),
    (4014, 3013, 2005, 1, 2100),
    (4015, 3014, 2005, 1, 2400),
    (4016, 3015, 2007, 1, 1500)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id),
    region_id = VALUES(region_id),
    max_count = VALUES(max_count),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5001, 'DAILY_EXPLORE_1', '完成一次区域探索', 'EXPLORE', 1, 'QI_REFINING', NULL, JSON_OBJECT('exp', 80, 'spiritStone', 20, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_HEAL_PILL', 'quantity', 1))), 1),
    (5002, 'DAILY_BATTLE_1', '赢得一次 NPC 战斗', 'BATTLE', 1, 'QI_REFINING', NULL, JSON_OBJECT('exp', 120, 'spiritStone', 30, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1), JSON_OBJECT('code', 'IRONWOOD_SWORD', 'quantity', 1))), 1),
    (5003, 'DAILY_USE_PILL_1', '服用一次丹药', 'USE_PILL', 1, 'QI_REFINING', NULL, JSON_OBJECT('exp', 60, 'spiritStone', 15), 1),
    (5004, 'DAILY_SKILL_1', '学习或升级一次功法', 'LEARN_SKILL', 1, 'QI_REFINING', NULL, JSON_OBJECT('exp', 90, 'spiritStone', 25), 1),
    (5005, 'DAILY_EXPLORE_3', '完成三次探索行动', 'EXPLORE', 3, 'QI_REFINING', NULL, JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))), 1),
    (5006, 'DAILY_PROFESSION_1', '完成一次副业炼制', 'PROFESSION_CRAFT', 1, 'QI_REFINING', NULL, JSON_OBJECT('exp', 100, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))), 1),
    (5007, 'DAILY_SECRET_REALM_1', '推进一次秘境', 'SECRET_REALM', 1, 'QI_REFINING', NULL, JSON_OBJECT('exp', 140, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1))), 1),
    (5008, 'DAILY_CRAFT_SUPPLY_2', '完成两次补给炼制', 'PROFESSION_CRAFT', 2, 'QI_REFINING', NULL, JSON_OBJECT('exp', 150, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1))), 1),
    (5009, 'DAILY_FERRY_MINE_BATTLE', '清剿一次渡矿敌踪', 'BATTLE', 1, 'QI_REFINING', NULL, JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5010, 'DAILY_CORE_LIGHT_PRACTICE', '完成两次金丹照影修行', 'EXPLORE', 2, 'GOLDEN_CORE', NULL, JSON_OBJECT('exp', 260, 'spiritStone', 68, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 1),
    (5011, 'DAILY_CORE_PATTERN_TRACING', '完成一次丹纹复描', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_TRACING_210M')), JSON_OBJECT('exp', 220, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5012, 'DAILY_CORE_PATTERN_WARDING', '完成一次守影定纹', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_WARDING_240M')), JSON_OBJECT('exp', 240, 'spiritStone', 62, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1))), 1),
    (5013, 'DAILY_CORE_PATTERN_CORRIDOR', '追踪一次丹纹回廊', 'EXPLORE', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('chainCode', 'CORE_PATTERN_CORRIDOR')), JSON_OBJECT('exp', 250, 'spiritStone', 66, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5031, 'DAILY_CORE_LIGHT_CLUE', '完成一次丹光照影线索', 'EXPLORE', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('chainCode', 'CORE_LIGHT_CLUE')), JSON_OBJECT('exp', 235, 'spiritStone', 62, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5032, 'DAILY_RUINS_CORE_LIGHT_FILAMENT', '完成一次丹光细缕收拢', 'EXPLORE', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('event', 'RUINS_CORE_LIGHT_FILAMENT', 'choice', 'COLLECT_FILAMENT', 'rewardItem', 'CORE_LIGHT_FRAGMENT', 'success', 'true')), JSON_OBJECT('exp', 230, 'spiritStone', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5033, 'DAILY_RUINS_DAIS_SWORD_MARK', '完成一次台边剑痕引光', 'EXPLORE', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('event', 'RUINS_DAIS_SWORD_MARK', 'choice', 'TRACE_SWORD_MARK', 'rewardItem', 'RUIN_SWORD_FRAGMENT', 'success', 'true')), JSON_OBJECT('exp', 225, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5014, 'DAILY_CORE_PATTERN_TUNING', '完成一次回廊调纹', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_CORRIDOR_TUNING_240M')), JSON_OBJECT('exp', 255, 'spiritStone', 68, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 1),
    (5015, 'DAILY_CORE_PATTERN_SETTLED_CHARM', '重调一次丹纹定佩', 'PROFESSION_CRAFT', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'CORE_PATTERN_SETTLED_CHARM_RECIPE')), JSON_OBJECT('exp', 265, 'spiritStone', 72, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5016, 'DAILY_CORE_PATTERN_CHARM_TEMPERING', '完成一次定佩温养', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M')), JSON_OBJECT('exp', 280, 'spiritStone', 76, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 1),
    (5017, 'DAILY_CORE_PATTERN_CHARM_PATROL', '完成一次定佩巡纹', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_SETTLED_CHARM_PATROL_360M')), JSON_OBJECT('exp', 295, 'spiritStone', 82, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5030, 'DAILY_CORE_LIGHT_TEMPERING', '完成一次金丹照影温养', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_LIGHT_TEMPERING_240M')), JSON_OBJECT('exp', 245, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1))), 1),
    (5029, 'DAILY_CORE_LIGHT_EDGE_TUNING', '完成一次丹光试锋', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_LIGHT_EDGE_TUNING_240M')), JSON_OBJECT('exp', 250, 'spiritStone', 66, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 1),
    (5018, 'DAILY_MARKET_PATTERN_LEDGER', '完成一次青云墨账', 'EXPLORE', 1, 'QI_REFINING', JSON_OBJECT('detail', JSON_OBJECT('chainCode', 'MARKET_PATTERN_LEDGER', 'status', 'COMPLETED')), JSON_OBJECT('exp', 130, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5019, 'DAILY_MARKET_PATTERN_LEDGER_REVIEW', '完成一次墨账复核', 'EXPLORE', 1, 'QI_REFINING', JSON_OBJECT('detail', JSON_OBJECT('event', 'MARKET_PATTERN_LEDGER_REVIEW', 'choice', 'BUY_LEDGER_INK_SAMPLE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')), JSON_OBJECT('exp', 120, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5020, 'DAILY_FERRY_TIDEWARD_STOCK', '完成一次避潮备药', 'EXPLORE', 1, 'QI_REFINING', JSON_OBJECT('detail', JSON_OBJECT('event', 'FERRY_TIDEWARD_STOCK', 'choice', 'BUY_TIDEWARD_PILL', 'rewardItem', 'TIDEWARD_PILL', 'success', 'true')), JSON_OBJECT('exp', 115, 'spiritStone', 30, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))), 1),
    (5021, 'DAILY_MINE_BRACER_CACHE', '完成一次护脉残匣', 'EXPLORE', 1, 'QI_REFINING', JSON_OBJECT('detail', JSON_OBJECT('event', 'MINE_BRACER_CACHE', 'choice', 'PRY_VEIN_CORE', 'rewardItem', 'IRON_VEIN_CORE', 'success', 'true')), JSON_OBJECT('exp', 125, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))), 1),
    (5022, 'DAILY_WASTE_BONE_CACHE', '完成一次焦骨藏匣', 'EXPLORE', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('event', 'WASTE_BONE_CACHE', 'choice', 'OPEN_CACHE', 'rewardItem', 'SCORCHED_BONE_PLATE', 'success', 'true')), JSON_OBJECT('exp', 145, 'spiritStone', 38, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))), 1),
    (5034, 'DAILY_MINE_SWORD_BLANK', '完成一次剑坯矿槽引锋', 'EXPLORE', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('event', 'MINE_SWORD_BLANK_SLOT', 'choice', 'PRY_SHARP_FRAGMENT', 'rewardItem', 'RUIN_SWORD_FRAGMENT', 'success', 'true')), JSON_OBJECT('exp', 140, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5035, 'DAILY_SECT_MINE_SWORD_BLANK', '完成一次矿槽剑坯宗门校验', 'SECT_CONTRIBUTION', 54, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_BLANK')), JSON_OBJECT('exp', 160, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5036, 'DAILY_MINE_SWORD_BLANK_TEMPERING', '完成一次剑坯温养', 'LONG_TASK', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_BLANK_TEMPERING_150M')), JSON_OBJECT('exp', 165, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5037, 'DAILY_MINE_SWORD_BLANK_EDGE', '完成一次矿槽温锋剑锻造', 'PROFESSION_CRAFT', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'MINE_SWORD_BLANK_EDGE_RECIPE')), JSON_OBJECT('exp', 175, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5038, 'DAILY_MINE_SWORD_TRIAL_SHADE', '击破一次矿槽试剑影', 'BATTLE', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('npc', 'MINE_SWORD_TRIAL_SHADE')), JSON_OBJECT('exp', 185, 'spiritStone', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5039, 'DAILY_MINE_SWORD_TRIAL_REFORGE', '完成一次试剑回炉', 'LONG_TASK', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_TRIAL_REFORGE_120M')), JSON_OBJECT('exp', 170, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5040, 'DAILY_SECT_MINE_SWORD_TRIAL_REVIEW', '完成一次矿槽试剑宗门复核', 'SECT_CONTRIBUTION', 58, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_TRIAL_REVIEW')), JSON_OBJECT('exp', 170, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 1),
    (5041, 'DAILY_MINE_SWORD_TRIAL_DOSSIER', '完成一次矿槽试剑卷宗', 'EXPLORE', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('chainCode', 'MINE_SWORD_TRIAL_DOSSIER', 'status', 'COMPLETED')), JSON_OBJECT('exp', 155, 'spiritStone', 40, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5042, 'DAILY_SECT_MINE_SWORD_DOSSIER_COPY', '完成一次试剑卷宗抄录', 'SECT_CONTRIBUTION', 60, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_DOSSIER_COPY')), JSON_OBJECT('exp', 175, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 1),
    (5043, 'DAILY_MINE_SWORD_DOSSIER_PROOFING', '完成一次试剑卷宗校样', 'LONG_TASK', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_DOSSIER_PROOFING_180M')), JSON_OBJECT('exp', 180, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5044, 'DAILY_MINE_SWORD_DOSSIER_SIGIL', '完成一次试剑校样剑印锻造', 'PROFESSION_CRAFT', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'MINE_SWORD_DOSSIER_SIGIL_RECIPE')), JSON_OBJECT('exp', 185, 'spiritStone', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5045, 'DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW', '完成一次试剑剑印复校', 'LONG_TASK', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M')), JSON_OBJECT('exp', 190, 'spiritStone', 52, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5046, 'DAILY_MINE_SWORD_SIGIL_RETURN_SLOT', '完成一次矿槽回印复测', 'EXPLORE', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('event', 'MINE_SWORD_SIGIL_RETURN_SLOT', 'choice', 'SETTLE_SIGIL_TRACE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')), JSON_OBJECT('exp', 160, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1),
    (5047, 'DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE', '完成一次回印样本登记', 'SECT_CONTRIBUTION', 62, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_SIGIL_FIELD_NOTE')), JSON_OBJECT('exp', 180, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 1),
    (5048, 'DAILY_MINE_SWORD_SIGIL_ANCHOR', '完成一次回印定槽', 'LONG_TASK', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_SIGIL_ANCHOR_240M')), JSON_OBJECT('exp', 195, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5023, 'DAILY_ASH_BELL_TUNING', '完成一次灰响调炉', 'LONG_TASK', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'ASH_BELL_TUNING_180M')), JSON_OBJECT('exp', 175, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))), 1),
    (5024, 'DAILY_ASH_HEARTH_STILLNESS', '完成一次熔窟定息', 'LONG_TASK', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'ASH_HEARTH_STILLNESS_180M')), JSON_OBJECT('exp', 185, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1))), 1),
    (5025, 'DAILY_CORE_SEED_PILL', '完成一次凝丹引炼制', 'PROFESSION_CRAFT', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'CORE_SEED_PILL_RECIPE')), JSON_OBJECT('exp', 205, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1))), 1),
    (5026, 'DAILY_CORE_PRESSURE_PILL', '完成一次丹压丸炼制', 'PROFESSION_CRAFT', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'CORE_PRESSURE_PILL_RECIPE')), JSON_OBJECT('exp', 235, 'spiritStone', 62, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1),
    (5027, 'DAILY_CORE_LIGHT_SWORD', '完成一次丹光小剑锻造', 'PROFESSION_CRAFT', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'CORE_LIGHT_SWORD_RECIPE')), JSON_OBJECT('exp', 255, 'spiritStone', 68, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 1),
    (5028, 'DAILY_CORE_PATTERN_TALISMAN', '完成一次丹纹护符绘制', 'PROFESSION_CRAFT', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'CORE_PATTERN_TALISMAN_RECIPE')), JSON_OBJECT('exp', 245, 'spiritStone', 66, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6001, 'LOW_HEAL_PILL', '小还丹', 'PILL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 45))), '日常目标、探索、低阶妖兽', '恢复少量气血，适合练气期外出前准备。', 1),
    (6002, 'LOW_QI_PILL', '凝气丹', 'PILL', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 35), JSON_OBJECT('type', 'ADD_EXP', 'value', 40))), '日常目标、灵田采集', '补充灵力并提供少量修为。', 1),
    (6003, 'SPIRIT_HERB', '凝露草', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '灵田、迷雾林', '常见灵草，可作为后续炼丹材料。', 1),
    (6004, 'WOLF_FANG', '狼妖牙', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '灰鬃狼妖', '低阶妖兽材料，可用于后续装备打造。', 1),
    (6005, 'BREAKTHROUGH_PILL', '破障丹', 'PILL', 'RARE', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'ADD_EXP', 'value', 180), JSON_OBJECT('type', 'RESTORE_MP', 'value', 80))), '迷雾林奇遇、精英守卫', '短时间内凝聚灵机，为突破前的准备提供帮助。', 1),
    (6006, 'CLEAR_TOXIN_PILL', '清灵丹', 'PILL', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'CLEAR_PILL_TOXIN', 'value', 1))), '日常目标、灵田采集、后续炼丹', '化开丹田杂质，清除当前丹毒。', 1),
    (6007, 'SMALL_SPIRIT_STONE_POUCH', '碎灵石袋', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '妖兽掉落、坊市交易', '装着碎灵石的小布袋，可作为后续交易和任务材料。', 1),
    (6008, 'BONE_TEMPERING_POWDER', '淬骨散', 'PILL', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 30), JSON_OBJECT('type', 'ADD_EXP', 'value', 55))), '石皮山豕、灵田守卫', '药性猛烈，能短暂温养筋骨并推动修为。', 1),
    (6009, 'RUIN_SWORD_FRAGMENT', '遗迹剑片', 'MATERIAL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '上古遗迹、遗迹剑影', '断裂剑器残片，仍残留一丝锋锐剑意。', 1),
    (6010, 'MINOR_MERIDIAN_PILL', '通脉丸', 'PILL', 'RARE', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 60), JSON_OBJECT('type', 'ADD_EXP', 'value', 90))), '雾中行商、遗迹探索', '疏通经脉的温和丹药，适合突破前调息。', 1),
    (6011, 'SHADOW_RETREAT_TALISMAN', '遁影符', 'TALISMAN', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('battleSupply', 'RETREAT_GUARD'), '制符、副业、散修劫客', '斗法前携带的撤退符箓，战败时自动燃尽，降低撤退损失并保留后续线索。', 1),
    (6012, 'BLACK_IRON_ORE', '黑铁矿', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '黑石矿脉、矿卫掉落', '沉重的低阶灵矿，可用于炼器、宗门资源点和坊市求购。', 1),
    (6013, 'WATER_SPIRIT_SHELL', '水灵贝', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '清溪渡口、水泽精怪', '含有温和水灵的贝壳，是炼丹调和和坊市短期需求材料。', 1),
    (6014, 'FIRE_BONE_CHIP', '炎骨片', 'MATERIAL', 'UNCOMMON', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '炎荒外缘、炎骨兽', '带有余温的兽骨碎片，可用于筑基后的护甲与火系补给。', 1),
    (6015, 'WARM_JADE_DEW', '温玉露', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '灵田、清溪渡口、副业日常', '温和的玉色灵露，可调和丹性，是练气期补给配方的稳定辅材。', 1),
    (6016, 'STONE_VEIN_SAND', '脉纹石砂', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '黑石矿脉、炼器派遣', '从矿脉边角筛出的细砂，带有浅淡地脉纹路，适合炼制护符与修补法器。', 1),
    (6017, 'FIRE_CALM_POWDER', '伏火散', 'PILL', 'UNCOMMON', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 55), JSON_OBJECT('type', 'RESTORE_MP', 'value', 30))), '炎荒材料炼丹、宗门巡查', '以水灵贝压住火骨燥性的粉散，筑基修士进入炎荒前常备。', 1),
    (6018, 'VEIN_STABILIZING_PILL', '固脉丹', 'PILL', 'RARE', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 70), JSON_OBJECT('type', 'ADD_EXP', 'value', 120))), '副业炼丹、坊市求购', '稳住经脉的小丹，适合练气后段准备突破或秘境前调息。', 1),
    (6019, 'BRINE_SPIRIT_INK', '咸灵墨', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '清溪渡口、青云坊墨价、青云墨账复核、潮舟劫修、制符配方', '以水灵贝粉和渡口咸潮调成的灵墨，适合绘制水系护符和补给标记。', 1),
    (6020, 'IRON_VEIN_CORE', '铁脉心', 'MATERIAL', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '黑石矿脉、脉石潜伏者', '矿脉深处偶尔凝成的铁色核心，可用于稳固低阶护具。', 1),
    (6021, 'TIDEWARD_PILL', '避潮丹', 'PILL', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 35), JSON_OBJECT('type', 'RESTORE_MP', 'value', 45))), '炼丹、清溪渡口、宗门商店', '以咸灵墨和水灵贝调和的小丹，适合水路探索或战后调息。', 1),
    (6022, 'ASH_BONE_DUST', '灰骨粉', 'MATERIAL', 'UNCOMMON', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '炎荒外缘、灰骨猎修', '炎骨被热砂磨成的细粉，可入丹也可调和护身灰纹。', 1),
    (6023, 'SCORCHED_BONE_PLATE', '焦骨板', 'MATERIAL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '炎荒外缘、焦骨巡卫', '巡营阵旗烧结出的骨板，仍残留稳定火行阵纹。', 1),
    (6024, 'ASH_GUARD_POWDER', '灰骨护脉散', 'PILL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 70), JSON_OBJECT('type', 'RESTORE_MP', 'value', 45))), '炎荒炼丹、宗门清剿补给', '以灰骨粉和伏火散调成的粉散，能在炎荒热浪中稳住气血。', 1),
    (6025, 'ASH_HEART_CINDER', '炉心灰晶', 'MATERIAL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '灰烬熔窟炉心、洞府温炉', '灰烬熔窟深处凝出的暗红灰晶，可温养道基火息，也能作为符器炉心。', 1),
    (6026, 'VAULT_STILLNESS_PILL', '熔窟定息丹', 'PILL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 58), JSON_OBJECT('type', 'ADD_EXP', 'value', 95))), '灰烬熔窟炼丹、洞府调息', '以炉心灰晶压住火息后炼成的定息丹，适合筑基中后段秘境后调息。', 1),
    (6027, 'CORE_SEED_PILL', '凝丹引', 'PILL', 'EPIC', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 80), JSON_OBJECT('type', 'ADD_EXP', 'value', 140))), '灰烬熔窟、筑基金丹前炼丹', '以炉心灰晶、定息丹和遗迹剑片合炼的金丹前引，能把道基火息暂时压成丹胚。', 1),
    (6028, 'CORE_LIGHT_FRAGMENT', '丹光碎片', 'MATERIAL', 'RARE', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '金丹照影台、遗迹金光', '金丹照影台中剥落的细碎丹光，可用于稳定初成金丹的灵压。', 1),
    (6029, 'CORE_PRESSURE_PILL', '丹压丸', 'PILL', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 95), JSON_OBJECT('type', 'ADD_EXP', 'value', 180))), '金丹照影台、炼丹调压', '以丹光碎片和熔窟定息丹合炼的小丸，适合金丹初成后收束外泄灵压。', 1),
    (6030, 'LIGHTNING_MARROW', '雷劫髓', 'MATERIAL', 'EPIC', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '风雷天门、雷劫试坛、金丹后高危探索', '雷劫落地后凝出的髓光，可牵引雷灵根重塑。', 1),
    (6031, 'PURE_JADE_MARROW', '无垢玉髓', 'MATERIAL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '秘境深层、宗门高级补给、坊市稀有求购', '温和无垢的玉髓，用于重塑经脉时稳定灵机。', 1),
    (6032, 'SPIRIT_SEAL_TALISMAN', '镇灵符', 'TALISMAN', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '制符副业、宗门商店、遗迹封印事件', '压住灵根转化时外溢灵机的符箓。', 1),
    (6033, 'MYSTIC_ICE_CORE', '玄冰灵核', 'MATERIAL', 'EPIC', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '寒潭、水府、冰裂矿线高危探索', '极寒水脉中孕出的冰核，可牵引冰灵根重塑。', 1),
    (6034, 'MERIDIAN_GUARD_PILL', '护脉丹', 'PILL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 80))), '炼丹副业、金丹前秘境、宗门补给', '护住经脉的丹药，是灵根重塑的稳定辅材。', 1),
    (6035, 'HEAVEN_MARROW_CRYSTAL', '天髓晶', 'MATERIAL', 'LEGENDARY', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '金丹照影台、风雷天门首通、星海外环', '天光凝髓成晶，可牵引天灵根重塑。', 1),
    (6036, 'CREATION_SPIRIT_DEW', '造化灵液', 'MATERIAL', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '秘境首通、深层探索、宗门高阶兑换', '蕴含造化生机的灵液，能缓和灵根转化的冲击。', 1),
    (6037, 'CHAOS_SOURCE_CORE', '混沌源核', 'MATERIAL', 'LEGENDARY', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '星海陨核矿坑、古星坞、后期秘境核心', '混沌灵机凝成的核心，是重塑混沌灵根的主材。', 1),
    (6038, 'FIVE_ELEMENT_ORIGIN', '五行本源', 'MATERIAL', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '五行高危地标、秘境深层、宗门高阶兑换', '五行灵机压缩后的本源结晶，可作为混沌重塑辅材。', 1),
    (6101, 'IRONWOOD_SWORD', '铁木剑', 'EQUIPMENT', 'COMMON', 'QI_REFINING', JSON_OBJECT('slot', 'WEAPON', 'attack', 6), '灰鬃狼妖、灵田任务', '以铁木炼成的低阶法器，能稳定导出剑气。', 1),
    (6102, 'SPIRIT_VINE_ROBE', '青藤法袍', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'ARMOR', 'hp', 24, 'defense', 4), '守药灵傀、迷雾林', '藤纹中藏着温和灵力，能护住经脉与要害。', 1),
    (6103, 'MIST_JADE_CHARM', '雾玉护符', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'mp', 30, 'defense', 3), '上古遗迹、散修劫客', '雾玉内含微弱神识回响，适合筑基后温养。', 1),
    (6104, 'STONE_SKIN_BOOTS', '石皮步履', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'BOOTS', 'hp', 18, 'defense', 2), '石皮山豕', '以山豕石皮缝制的步履，沉重但护身。', 1),
    (6105, 'RUIN_EDGE_SWORD', '残碑剑', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'WEAPON', 'attack', 14, 'mp', 12), '遗迹剑影', '残碑剑痕炼成的短剑，出鞘时有微弱碑鸣。', 1),
    (6106, 'STREAM_CLOUD_BOOTS', '溪云履', 'EQUIPMENT', 'COMMON', 'QI_REFINING', JSON_OBJECT('slot', 'BOOTS', 'hp', 10, 'mp', 8), '清溪渡口、水泽精怪', '轻便的渡口法履，能稳住湿滑地面上的灵力步伐。', 1),
    (6107, 'BLACK_IRON_AXE', '黑铁矿斧', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'WEAPON', 'attack', 9, 'defense', 1), '黑石矿脉、矿卫掉落', '矿工法器改造而成，笨重但破甲稳定。', 1),
    (6108, 'FLAME_BONE_ARMOR', '炎骨甲', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'ARMOR', 'hp', 36, 'attack', 2, 'defense', 7), '炎荒外缘、炎骨兽', '以炎骨片和皮革缝成的护甲，筑基后能承受灼热灵压。', 1),
    (6109, 'STREAM_JADE_CHARM', '溪玉符坠', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'TALISMAN', 'mp', 18, 'defense', 2), '清溪渡口、制符配方、宗门商店', '以水灵贝和脉纹石砂压成的护符，能让练气后段的灵力流转更稳。', 1),
    (6110, 'VEIN_GUARD_BRACER', '护脉腕甲', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'ARMOR', 'hp', 16, 'mp', 6, 'defense', 3), '黑石矿脉、炼器配方、宗门商店', '以铁脉心和脉纹石砂锻成的护腕，能缓冲矿脉震劲。', 1),
    (6111, 'EMBER_EDGE_RING', '烬刃戒', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'attack', 3, 'mp', 14), '炎荒外缘、灰骨猎修、制符配方', '以咸灵墨封住余烬刃意的小戒，适合筑基初期火行攻势。', 1),
    (6112, 'CHARRED_BONE_ARMGUARD', '焦骨臂甲', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'ARMOR', 'hp', 30, 'defense', 5, 'attack', 1), '炎荒外缘、焦骨巡卫、炼器配方', '焦骨板和炎骨甲片重新缝锻的臂甲，能承受短促热浪冲击。', 1),
    (6113, 'ASH_RESONANCE_BELL', '灰响铃', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'mp', 20, 'defense', 2, 'attack', 2), '灰烬熔窟、炼器台温炉', '以炉心灰晶和焦骨板炼成的小铃，轻响时能稳住火息与护体灵纹。', 1),
    (6114, 'CORE_LIGHT_CHARM', '丹光符坠', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'TALISMAN', 'mp', 28, 'attack', 4, 'defense', 2), '金丹照影台首通', '以丹光碎片封成的金丹初期符坠，能让新成金丹的灵压不至外泄。', 1),
    (6115, 'CORE_LIGHT_SWORD', '丹光小剑', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'WEAPON', 'attack', 20, 'mp', 18), '金丹照影台、炼器台锻造', '以丹光碎片贴合残碑剑意重炼的小剑，适合金丹初期把外放灵压收束成稳定剑芒。', 1),
    (6116, 'CORE_PATTERN_TALISMAN', '丹纹护符', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'TALISMAN', 'mp', 24, 'defense', 4, 'attack', 1), '丹光照影线索、制符台绘制', '以咸灵墨拓下照影台丹纹，再封入丹光碎片，能帮助金丹初期修士稳住灵压回潮。', 1),
    (6117, 'CORE_PATTERN_SETTLED_CHARM', '丹纹定佩', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'TALISMAN', 'mp', 30, 'defense', 5, 'attack', 2), '丹纹回廊、制符台重调', '以丹纹护符为底，重新压入回廊调纹后的丹光与潮灵墨，能让金丹初期修士更稳地承受灵压回潮。', 1),
    (6118, 'MINE_SWORD_BLANK_EDGE', '矿槽温锋剑', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'WEAPON', 'attack', 16, 'mp', 10, 'defense', 1), '黑石矿脉、剑坯温养、炼器台锻造', '以矿槽剑坯的锋意碎片、黑铁矿和铁脉心锻成的过渡剑器，能在筑基中段提前适应遗迹剑意。', 1),
    (6119, 'MINE_SWORD_DOSSIER_SIGIL', '试剑校样剑印', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'attack', 2, 'defense', 2, 'mp', 14), '试剑卷宗校样、炼器台锻造', '把校样后的黑铁矿账和剑片残注封成的小印，可在筑基中段稳住矿槽温锋剑留下的细碎剑意。', 1),
    (6120, 'MINE_SWORD_SIGIL_ANCHOR', '回印定槽钉', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'attack', 2, 'defense', 3, 'mp', 16), '矿槽回印复测、回印定槽', '把回印复测后的旧槽气机压成一枚小钉，可让筑基修士在矿槽旧路中更稳地承接温锋剑余意。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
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
    (12113, 'BRINE_SPIRIT_INK_RECIPE', 'TALISMAN', '调制咸灵墨', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)), 'professionExp', 18),
        JSON_ARRAY('渡口补给', '符墨材料', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12114, 'TIDEWARD_PILL_RECIPE', 'ALCHEMY', '炼制避潮丹', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'TIDEWARD_PILL', 'quantity', 1)), 'professionExp', 26),
        JSON_ARRAY('水路探索', '战后调息', '渡口补给'),
        JSON_OBJECT('base', 100),
        1),
    (12115, 'VEIN_GUARD_BRACER_RECIPE', 'ARTIFACT', '锻造护脉腕甲', 2,
        JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 2), JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'VEIN_GUARD_BRACER', 'quantity', 1)), 'professionExp', 30),
        JSON_ARRAY('炼器', '矿脉材料', '护具'),
        JSON_OBJECT('base', 100),
        1),
    (12116, 'ASH_GUARD_POWDER_RECIPE', 'ALCHEMY', '炼制灰骨护脉散', 3,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1), JSON_OBJECT('code', 'FIRE_CALM_POWDER', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1)), 'professionExp', 38),
        JSON_ARRAY('炎荒补给', '筑基调息', '清剿准备'),
        JSON_OBJECT('base', 100),
        1),
    (12117, 'EMBER_EDGE_RING_RECIPE', 'TALISMAN', '炼封烬刃戒', 3,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'EMBER_EDGE_RING', 'quantity', 1)), 'professionExp', 42),
        JSON_ARRAY('火行攻势', '筑基护符', '炎荒掉落'),
        JSON_OBJECT('base', 100),
        1),
    (12118, 'CHARRED_BONE_ARMGUARD_RECIPE', 'ARTIFACT', '锻造焦骨臂甲', 3,
        JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1), JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CHARRED_BONE_ARMGUARD', 'quantity', 1)), 'professionExp', 48),
        JSON_ARRAY('筑基护具', '炎荒材料', '清剿装备'),
        JSON_OBJECT('base', 100),
        1),
    (12119, 'VAULT_STILLNESS_PILL_RECIPE', 'ALCHEMY', '炼制熔窟定息丹', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1), JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1)), 'professionExp', 54),
        JSON_ARRAY('秘境后调息', '筑基进阶', '火息稳定'),
        JSON_OBJECT('base', 100),
        1),
    (12120, 'ASH_RESONANCE_BELL_RECIPE', 'ARTIFACT', '锻造灰响铃', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1), JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_RESONANCE_BELL', 'quantity', 1)), 'professionExp', 60),
        JSON_ARRAY('秘境符器', '火息护持', '筑基法器'),
        JSON_OBJECT('base', 100),
        1),
    (12126, 'MINE_SWORD_BLANK_EDGE_RECIPE', 'ARTIFACT', '锻造矿槽温锋剑', 3,
        JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2), JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_BLANK_EDGE', 'quantity', 1)), 'professionExp', 52),
        JSON_ARRAY('筑基剑器', '矿槽锋意', '丹光小剑前置'),
        JSON_OBJECT('base', 100),
        1),
    (12127, 'MINE_SWORD_DOSSIER_SIGIL_RECIPE', 'ARTIFACT', '锻造试剑校样剑印', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_DOSSIER_SIGIL', 'quantity', 1)), 'professionExp', 60),
        JSON_ARRAY('筑基符器', '试剑卷宗', '材料校样'),
        JSON_OBJECT('base', 100),
        1),
    (12128, 'MINE_SWORD_SIGIL_ANCHOR_RECIPE', 'ARTIFACT', '锻造回印定槽钉', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_DOSSIER_SIGIL', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_SIGIL_ANCHOR', 'quantity', 1)), 'professionExp', 66),
        JSON_ARRAY('筑基符器', '矿槽回印', '旧路定槽'),
        JSON_OBJECT('base', 100),
        1),
    (12129, 'SPIRIT_SEAL_TALISMAN_RECIPE', 'TALISMAN', '绘制镇灵符', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'VEIN_STABILIZING_PILL', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_SEAL_TALISMAN', 'quantity', 1)), 'professionExp', 76),
        JSON_ARRAY('灵根重塑', '稳定符箓', '宗门委托'),
        JSON_OBJECT('base', 100),
        1),
    (12130, 'MERIDIAN_GUARD_PILL_RECIPE', 'ALCHEMY', '炼制护脉丹', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'VEIN_STABILIZING_PILL', 'quantity', 1), JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 2), JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MERIDIAN_GUARD_PILL', 'quantity', 1)), 'professionExp', 78),
        JSON_ARRAY('灵根重塑', '经脉护持', '炼丹稳定'),
        JSON_OBJECT('base', 100),
        1),
    (12121, 'CORE_SEED_PILL_RECIPE', 'ALCHEMY', '炼制凝丹引', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1), JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_SEED_PILL', 'quantity', 1)), 'professionExp', 72),
        JSON_ARRAY('金丹前准备', '筑基圆满', '秘境后段'),
        JSON_OBJECT('base', 100),
        1),
    (12122, 'CORE_PRESSURE_PILL_RECIPE', 'ALCHEMY', '炼制丹压丸', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PRESSURE_PILL', 'quantity', 1)), 'professionExp', 82),
        JSON_ARRAY('金丹初期', '秘境后调息', '灵压稳定'),
        JSON_OBJECT('base', 100),
        1),
    (12123, 'CORE_LIGHT_SWORD_RECIPE', 'ARTIFACT', '锻造丹光小剑', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_SWORD', 'quantity', 1)), 'professionExp', 90),
        JSON_ARRAY('金丹初期', '遗迹剑意', '丹光炼器'),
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
    profession_code = VALUES(profession_code),
    min_level = VALUES(min_level),
    input_json = VALUES(input_json),
    output_json = VALUES(output_json),
    usage_tags_json = VALUES(usage_tags_json),
    success_rate_json = VALUES(success_rate_json),
    enabled = VALUES(enabled);

INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7001,
        'FIELD_HERB_PATCH',
        2002,
        '灵田露草',
        'GATHER',
        '田埂边有一片刚凝露的灵草，附近没有明显妖气。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'PICK_CAREFULLY', 'label', '谨慎采摘', 'risk', 5, 'reward', JSON_OBJECT('exp', 45, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2)))),
            JSON_OBJECT('code', 'ABSORB_AURA', 'label', '就地吐纳', 'risk', 0, 'reward', JSON_OBJECT('exp', 90))
        ),
        20,
        1
    ),
    (
        7002,
        'MIST_MERCHANT',
        2003,
        '雾中行商',
        'MERCHANT',
        '一名行商在雾里摆出简陋摊位，只收少量灵石。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'BUY_QI_PILL', 'label', '购入凝气丹', 'costSpiritStone', 25, 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1)))),
            JSON_OBJECT('code', 'ASK_RUMOR', 'label', '打听遗迹传闻', 'risk', 0, 'reward', JSON_OBJECT('exp', 70, 'spiritStone', 5))
        ),
        12,
        1
    ),
    (
        7003,
        'MIST_BEAST_TRACE',
        2003,
        '妖兽踪迹',
        'RISK',
        '潮湿泥地上留下新鲜爪痕，继续追踪可能有收获。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'TRACK_BEAST', 'label', '追踪妖兽', 'risk', 35, 'reward', JSON_OBJECT('exp', 130, 'spiritStone', 25, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WOLF_FANG', 'quantity', 1)))),
            JSON_OBJECT('code', 'AVOID_BEAST', 'label', '绕路采药', 'risk', 8, 'reward', JSON_OBJECT('exp', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
        ),
        15,
        1
    ),
    (
        7004,
        'OUTER_SECT_QUIET_POOL',
        2001,
        '山坡静潭',
        'REST',
        '山坡背阴处有一汪浅潭，潭面浮着细碎灵光。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'MEDITATE_BY_POOL', 'label', '临潭调息', 'risk', 0, 'reward', JSON_OBJECT('exp', 55)),
            JSON_OBJECT('code', 'SCOOP_SPIRIT_WATER', 'label', '采集潭水', 'risk', 4, 'reward', JSON_OBJECT('exp', 25, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_HEAL_PILL', 'quantity', 1))))
        ),
        12,
        1
    ),
    (
        7005,
        'OUTER_SECT_OLD_MARKS',
        2001,
        '旧剑痕',
        'CHANCE',
        '山石上残留几道旧剑痕，像是前辈弟子练剑时留下。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'STUDY_MARKS', 'label', '观摩剑痕', 'risk', 3, 'reward', JSON_OBJECT('exp', 70)),
            JSON_OBJECT('code', 'TRACE_QI_FLOW', 'label', '循气推演', 'risk', 8, 'reward', JSON_OBJECT('exp', 95, 'spiritStone', 6))
        ),
        10,
        1
    ),
    (
        7006,
        'FIELD_WATER_ARRAY',
        2002,
        '灵田水阵',
        'GATHER',
        '灌溉水阵忽明忽暗，几处阵纹正漏出温和灵气。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'REPAIR_ARRAY', 'label', '修补阵纹', 'risk', 12, 'reward', JSON_OBJECT('exp', 75, 'spiritStone', 8)),
            JSON_OBJECT('code', 'COLLECT_DEW', 'label', '收集灵露', 'risk', 4, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
        ),
        12,
        1
    ),
    (
        7007,
        'FIELD_BOAR_TRAIL',
        2002,
        '翻土痕迹',
        'RISK',
        '灵田边缘被拱出一道深沟，泥土里混着石皮山豕的气味。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SET_SNARE', 'label', '布下简易套索', 'risk', 22, 'reward', JSON_OBJECT('exp', 115, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BONE_TEMPERING_POWDER', 'quantity', 1)))),
            JSON_OBJECT('code', 'REPORT_TRACKS', 'label', '记录踪迹上报', 'risk', 5, 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 18))
        ),
        10,
        1
    ),
    (
        7008,
        'FIELD_SEED_CACHE',
        2002,
        '旧种匣',
        'GATHER',
        '废弃草棚下埋着一只木匣，匣中灵种大多已经干瘪。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SORT_SEEDS', 'label', '筛选可用灵种', 'risk', 6, 'reward', JSON_OBJECT('exp', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2)))),
            JSON_OBJECT('code', 'SELL_EMPTY_BOX', 'label', '带回木匣换灵石', 'risk', 2, 'reward', JSON_OBJECT('spiritStone', 22))
        ),
        8,
        1
    ),
    (
        7009,
        'MIST_HERB_RIDGE',
        2003,
        '雾岭药坡',
        'GATHER',
        '雾气沿着药坡缓慢滚动，草叶上凝着淡青色露珠。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CLIMB_RIDGE', 'label', '攀上药坡', 'risk', 18, 'reward', JSON_OBJECT('exp', 90, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 3)))),
            JSON_OBJECT('code', 'LOW_PATH', 'label', '沿低处采集', 'risk', 9, 'reward', JSON_OBJECT('exp', 55, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
        ),
        12,
        1
    ),
    (
        7010,
        'MIST_ABANDONED_PACK',
        2003,
        '遗落行囊',
        'CHANCE',
        '树根旁有只被雾水泡旧的行囊，附近脚印早已散乱。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'OPEN_PACK', 'label', '打开行囊', 'risk', 16, 'reward', JSON_OBJECT('spiritStone', 35, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SMALL_SPIRIT_STONE_POUCH', 'quantity', 1)))),
            JSON_OBJECT('code', 'SEARCH_AROUND', 'label', '先搜索四周', 'risk', 8, 'reward', JSON_OBJECT('exp', 75))
        ),
        8,
        1
    ),
    (
        7011,
        'MIST_POISON_MIASMA',
        2003,
        '瘴雾岔路',
        'TRAP',
        '前方雾气泛着淡紫色，草木边缘有被腐蚀过的痕迹。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CROSS_FAST', 'label', '屏息疾行', 'risk', 32, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1)))),
            JSON_OBJECT('code', 'DETOUR_SLOWLY', 'label', '绕开瘴雾', 'risk', 10, 'reward', JSON_OBJECT('exp', 65))
        ),
        7,
        1
    ),
    (
        7012,
        'CAVE_AURA_DRIP',
        2004,
        '洞府灵滴',
        'GATHER',
        '临时洞府石乳滴落，灵气在地面汇成细小纹路。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'COLLECT_DRIP', 'label', '收集灵滴', 'risk', 8, 'reward', JSON_OBJECT('exp', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1)))),
            JSON_OBJECT('code', 'MEDITATE_PATTERN', 'label', '观纹吐纳', 'risk', 4, 'reward', JSON_OBJECT('exp', 150))
        ),
        12,
        1
    ),
    (
        7013,
        'CAVE_LOOSE_SEAL',
        2004,
        '松动禁制',
        'TRAP',
        '洞府侧室有一道禁制松动，灵光明灭之间传出轻微震响。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'STABILIZE_SEAL', 'label', '稳住禁制', 'risk', 20, 'reward', JSON_OBJECT('exp', 160, 'spiritStone', 30)),
            JSON_OBJECT('code', 'DRAW_BACK', 'label', '后撤观察', 'risk', 6, 'reward', JSON_OBJECT('exp', 80))
        ),
        8,
        1
    ),
    (
        7014,
        'CAVE_WALL_MANTRA',
        2004,
        '壁上残诀',
        'CHANCE',
        '洞壁有几行残缺小字，似乎记载着调息关窍。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'COPY_MANTRA', 'label', '临摹残诀', 'risk', 12, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BREAKTHROUGH_PILL', 'quantity', 1)))),
            JSON_OBJECT('code', 'MEMORIZE_ONLY', 'label', '只记要义', 'risk', 3, 'reward', JSON_OBJECT('exp', 95))
        ),
        7,
        1
    ),
    (
        7015,
        'RUINS_BROKEN_STELE',
        2005,
        '断碑微光',
        'CHANCE',
        '遗迹深处一截断碑微微发亮，碑面残留锋锐刻痕。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'TOUCH_STELE', 'label', '触摸碑痕', 'risk', 28, 'reward', JSON_OBJECT('exp', 180, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1)))),
            JSON_OBJECT('code', 'RUBBING_STELE', 'label', '拓印碑文', 'risk', 14, 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 35))
        ),
        10,
        1
    ),
    (
        7016,
        'RUINS_COLLAPSED_HALL',
        2005,
        '坍塌殿廊',
        'TRAP',
        '半截殿廊悬在碎石之间，里面隐约有灵石反光。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'ENTER_HALL', 'label', '钻入殿廊', 'risk', 38, 'reward', JSON_OBJECT('spiritStone', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SMALL_SPIRIT_STONE_POUCH', 'quantity', 2)))),
            JSON_OBJECT('code', 'PICK_OUTSIDE', 'label', '只取外侧碎石', 'risk', 12, 'reward', JSON_OBJECT('spiritStone', 45, 'exp', 70))
        ),
        8,
        1
    ),
    (
        7017,
        'RUINS_SWORD_ECHO',
        2005,
        '剑鸣回廊',
        'RISK',
        '空荡回廊里传来若有若无的剑鸣，越往深处越刺耳。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'FOLLOW_ECHO', 'label', '追随剑鸣', 'risk', 34, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_EDGE_SWORD', 'quantity', 1)))),
            JSON_OBJECT('code', 'LISTEN_OUTSIDE', 'label', '廊外听势', 'risk', 10, 'reward', JSON_OBJECT('exp', 95))
        ),
        5,
        1
    ),
    (
        7018,
        'RUINS_OLD_ALTAR',
        2005,
        '旧祭坛',
        'HIDDEN',
        '一座被尘土盖住的祭坛露出边角，阵纹仍有微弱余温。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'OFFER_STONES', 'label', '供上灵石', 'costSpiritStone', 40, 'risk', 18, 'reward', JSON_OBJECT('exp', 180, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MIST_JADE_CHARM', 'quantity', 1)))),
            JSON_OBJECT('code', 'CLEAN_ALTAR', 'label', '清理阵纹', 'risk', 22, 'reward', JSON_OBJECT('exp', 160, 'spiritStone', 30))
        ),
        4,
        1
    ),
    (
        7019,
        'CAVE_QUIET_BREATH',
        2004,
        '静息石室',
        'REST',
        '石室内没有明显机缘，却有稳定灵气沿地脉缓缓流转。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'LONG_BREATH', 'label', '长息吐纳', 'risk', 0, 'reward', JSON_OBJECT('exp', 130)),
            JSON_OBJECT('code', 'TRACE_VEIN', 'label', '追索地脉', 'risk', 16, 'reward', JSON_OBJECT('exp', 170, 'spiritStone', 20))
        ),
        10,
        1
    ),
    (
        7020,
        'FIELD_MARKET_RUNNER',
        2002,
        '坊市跑腿人',
        'MERCHANT',
        '一名跑腿弟子路过灵田，正替坊市收购低阶材料。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'TRADE_HERBS', 'label', '换取补给', 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1)), 'spiritStone', 8)),
            JSON_OBJECT('code', 'ASK_PRICE', 'label', '打听行情', 'risk', 0, 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 18))
        ),
        7,
        1
    ),
    (
        7021,
        'FERRY_SHELL_TIDE',
        2006,
        '退潮灵贝',
        'GATHER',
        '清溪退潮后，浅滩石缝里露出一串泛着水光的灵贝。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'PRY_SHELLS', 'label', '撬取灵贝', 'risk', 10, 'reward', JSON_OBJECT('exp', 75, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2)))),
            JSON_OBJECT('code', 'MARK_TIDE', 'label', '记录潮位', 'risk', 2, 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 16))
        ),
        12,
        1
    ),
    (
        7022,
        'FERRY_PRICE_BOARD',
        2006,
        '渡口价牌',
        'MERCHANT',
        '坊市跑船人在木牌上改写收购价，水灵贝和凝露草都被标了红圈。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'ASK_BUYER', 'label', '询问买家去向', 'risk', 0, 'reward', JSON_OBJECT('exp', 60, 'spiritStone', 18)),
            JSON_OBJECT('code', 'TRADE_SAMPLE', 'label', '换一枚通脉丸', 'costSpiritStone', 36, 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1))))
        ),
        10,
        1
    ),
    (
        7023,
        'FERRY_ESCORT_BOAT',
        2006,
        '护送渡舟',
        'RISK',
        '一艘载着药篓的小舟要穿过雾湾，船夫愿付灵石请修士护送。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'ESCORT_BOAT', 'label', '护送渡舟', 'risk', 24, 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)))),
            JSON_OBJECT('code', 'CHECK_CARGO', 'label', '先验看药篓', 'risk', 8, 'reward', JSON_OBJECT('exp', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
        ),
        8,
        1
    ),
    (
        7024,
        'FERRY_REED_WHISPER',
        2006,
        '芦苇低语',
        'CHANCE',
        '渡口外的芦苇无风自摇，像有水泽精怪在低声模仿人语。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'LISTEN_REEDS', 'label', '听辨低语', 'risk', 16, 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1)))),
            JSON_OBJECT('code', 'LIGHT_LANTERN', 'label', '点灯驱散水影', 'risk', 6, 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 20))
        ),
        6,
        1
    ),
    (
        7051,
        'FERRY_TIDEWARD_STOCK',
        2006,
        '避潮药篓',
        'MERCHANT',
        '渡口药篓刚从水路卸下，几瓶避潮丹被单独压在油纸下，船夫正按潮位高低调整价钱。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CHECK_TIDEWARD_STOCK', 'label', '核对避潮药数', 'risk', 0, 'reward', JSON_OBJECT('exp', 82, 'spiritStone', 20)),
            JSON_OBJECT('code', 'BUY_TIDEWARD_PILL', 'label', '购入一枚避潮丹', 'costSpiritStone', 46, 'risk', 0, 'reward', JSON_OBJECT('exp', 96, 'items', JSON_ARRAY(JSON_OBJECT('code', 'TIDEWARD_PILL', 'quantity', 1))))
        ),
        6,
        1
    ),
    (
        7025,
        'MINE_SURFACE_ORE',
        2007,
        '露天黑矿',
        'GATHER',
        '矿道外侧有几块新裂开的黑铁矿，矿气沉重但尚未深入地底。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CHISEL_ORE', 'label', '凿取矿石', 'risk', 18, 'reward', JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2)))),
            JSON_OBJECT('code', 'SORT_LOW_ORE', 'label', '筛出低品矿', 'risk', 6, 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 26))
        ),
        12,
        1
    ),
    (
        7026,
        'MINE_CRACKED_SUPPORT',
        2007,
        '裂木支架',
        'TRAP',
        '矿道支架被震裂，若不处理，后续采矿和宗门登记都会更危险。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'REINFORCE_SUPPORT', 'label', '加固支架', 'risk', 22, 'reward', JSON_OBJECT('exp', 130, 'spiritStone', 30)),
            JSON_OBJECT('code', 'RETREAT_MAP', 'label', '后撤绘制险图', 'risk', 8, 'reward', JSON_OBJECT('exp', 80, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))))
        ),
        9,
        1
    ),
    (
        7027,
        'MINE_GUARD_FOOTPRINT',
        2007,
        '矿卫足印',
        'RISK',
        '矿道湿土上有沉重脚印，边缘还残着土黄色阵光。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'FOLLOW_STEPS', 'label', '追踪矿卫', 'risk', 30, 'reward', JSON_OBJECT('exp', 150, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_AXE', 'quantity', 1)))),
            JSON_OBJECT('code', 'REPORT_PATTERN', 'label', '记录阵光纹路', 'risk', 10, 'reward', JSON_OBJECT('exp', 90, 'spiritStone', 34))
        ),
        7,
        1
    ),
    (
        7028,
        'MINE_SECT_MARKER',
        2007,
        '旧宗门界桩',
        'HIDDEN',
        '半截界桩埋在矿渣里，上面还能辨认出宗门早年的采矿印记。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'RUB_MARKER', 'label', '拓印界桩', 'risk', 12, 'reward', JSON_OBJECT('exp', 115, 'spiritStone', 42)),
            JSON_OBJECT('code', 'DIG_MARKER_BASE', 'label', '挖开界桩底座', 'risk', 26, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 3))))
        ),
        5,
        1
    ),
    (
        7029,
        'WASTE_FIRE_BONE',
        2008,
        '焦土火骨',
        'GATHER',
        '焦土里露出数枚温热骨片，火灵已经散去大半。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'COLLECT_BONES', 'label', '收取火骨', 'risk', 24, 'reward', JSON_OBJECT('exp', 160, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1)))),
            JSON_OBJECT('code', 'COOL_WITH_QI', 'label', '以灵力降温', 'risk', 14, 'reward', JSON_OBJECT('exp', 130, 'spiritStone', 36))
        ),
        10,
        1
    ),
    (
        7030,
        'WASTE_HEAT_MIRAGE',
        2008,
        '热浪幻影',
        'TRAP',
        '热浪中浮出一座虚假的石门，稍不留神就会被引向裂谷。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'ANCHOR_MIND', 'label', '守心穿过幻影', 'risk', 32, 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1)))),
            JSON_OBJECT('code', 'CIRCLE_AROUND', 'label', '绕开热浪', 'risk', 12, 'reward', JSON_OBJECT('exp', 115))
        ),
        8,
        1
    ),
    (
        7031,
        'WASTE_BEAST_LAIR',
        2008,
        '炎骨兽巢',
        'RISK',
        '焦石背后有新鲜爪痕，巢穴边缘堆着被烧裂的兽骨。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'BAIT_BEAST', 'label', '诱出炎骨兽', 'risk', 40, 'reward', JSON_OBJECT('exp', 230, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1)))),
            JSON_OBJECT('code', 'TAKE_BONE_SAMPLE', 'label', '只取骨片样本', 'risk', 18, 'reward', JSON_OBJECT('exp', 155, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1))))
        ),
        5,
        1
    ),
    (
        7032,
        'WASTE_PATROL_CAMP',
        2008,
        '废弃巡营',
        'CHANCE',
        '旧巡营的旗杆倒在沙里，残旗上还缝着宗门清剿标记。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'READ_PATROL_LOG', 'label', '翻看巡营旧录', 'risk', 16, 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 48)),
            JSON_OBJECT('code', 'SALVAGE_SUPPLY', 'label', '整理残余补给', 'risk', 20, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1))))
        ),
        7,
        1
    ),
    (
        7033,
        'FERRY_WET_DECK',
        2006,
        '湿甲木板',
        'TRAP',
        '渡口木板常年湿滑，脚下稍不留神就会滑入水中。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'STABILIZE_STEP', 'label', '稳住脚步', 'risk', 8, 'reward', JSON_OBJECT('exp', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
            JSON_OBJECT('code', 'USE_WIND', 'label', '借风跃过', 'risk', 14, 'reward', JSON_OBJECT('exp', 85, 'spiritStone', 20))
        ),
        10,
        1
    ),
    (
        7034,
        'FERRY_CARGO_CHECK',
        2006,
        '渡口货栈',
        'MERCHANT',
        '货栈里堆着药篓和矿样，掌柜正在清点能换多少灵石。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CHECK_SACKS', 'label', '清点药篓', 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)), 'spiritStone', 8)),
            JSON_OBJECT('code', 'ASK_GUILD', 'label', '询问宗门价目', 'risk', 0, 'reward', JSON_OBJECT('exp', 60, 'spiritStone', 14))
        ),
        8,
        1
    ),
    (
        7035,
        'MINE_GAS_SEEP',
        2007,
        '矿气渗口',
        'RISK',
        '黑石矿脉里有一处冒着细碎矿气的裂口，适合采样也适合试手。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SAMPLE_GAS', 'label', '采集矿气样', 'risk', 18, 'reward', JSON_OBJECT('exp', 100, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1)))),
            JSON_OBJECT('code', 'CAUTIOUS_LOOK', 'label', '先观察裂口', 'risk', 4, 'reward', JSON_OBJECT('exp', 55, 'spiritStone', 18))
        ),
        12,
        1
    ),
    (
        7036,
        'MINE_SUPPLY_HEAP',
        2007,
        '矿边补给堆',
        'GATHER',
        '采矿营旁边堆着拆开的药包、石砂和坏掉的护腕。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SORT_SUPPLIES', 'label', '整理补给堆', 'risk', 6, 'reward', JSON_OBJECT('exp', 75, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1)))),
            JSON_OBJECT('code', 'TAKE_MEDICINE', 'label', '带走药包', 'risk', 2, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'TIDEWARD_PILL', 'quantity', 1))))
        ),
        10,
        1
    ),
    (
        7037,
        'MINE_EARTH_SPIKE',
        2007,
        '石脉突刺',
        'TRAP',
        '矿脉边缘的地气突然上涌，地面裂出数道锋利石刺。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'DODGE_SPIKES', 'label', '闪避石刺', 'risk', 20, 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 28)),
            JSON_OBJECT('code', 'BREAK_SPIKES', 'label', '斩断石刺', 'risk', 28, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))))
        ),
        7,
        1
    ),
    (
        7038,
        'MINE_OLD_INK_MARK',
        2007,
        '旧墨印记',
        'HIDDEN',
        '矿洞旧墙上留着一串磨损严重的宗门墨印，像是早年运送补给时的记号。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'TRACE_ROUTE', 'label', '追溯补给路线', 'risk', 10, 'reward', JSON_OBJECT('exp', 95, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
            JSON_OBJECT('code', 'COPY_MARK', 'label', '临摹墨印', 'risk', 8, 'reward', JSON_OBJECT('exp', 80, 'spiritStone', 20))
        ),
        5,
        1
    ),
    (
        7050,
        'MINE_BRACER_CACHE',
        2007,
        '护脉残匣',
        'GATHER',
        '矿道侧壁嵌着一只震裂的旧匣，里面压着护腕内衬、铁脉心碎粒和一小包脉纹石砂。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'REFIT_BRACER_LINING', 'label', '重整护腕内衬', 'risk', 14, 'reward', JSON_OBJECT('exp', 105, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1)))),
            JSON_OBJECT('code', 'PRY_VEIN_CORE', 'label', '撬取铁脉心', 'risk', 24, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))))
        ),
        6,
        1
    ),
    (
        7039,
        'WASTE_EMBER_RIDGE',
        2008,
        '余烬山脊',
        'RISK',
        '山脊被炎火反复舔过，石缝里还残留着半干的灰烬和骨片。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CLIMB_RIDGE', 'label', '攀上山脊', 'risk', 22, 'reward', JSON_OBJECT('exp', 140, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1)))),
            JSON_OBJECT('code', 'FOLLOW_WIND', 'label', '顺风绕行', 'risk', 8, 'reward', JSON_OBJECT('exp', 80, 'spiritStone', 24))
        ),
        11,
        1
    ),
    (
        7040,
        'WASTE_BONE_CACHE',
        2008,
        '焦骨藏匣',
        'GATHER',
        '半埋在热砂里的旧匣被烧得发黑，匣口仍压着残余禁制。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'OPEN_CACHE', 'label', '破开旧匣', 'risk', 30, 'reward', JSON_OBJECT('exp', 175, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1)))),
            JSON_OBJECT('code', 'TAKE_ONLY_DUST', 'label', '只取灰骨粉', 'risk', 12, 'reward', JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))))
        ),
        9,
        1
    ),
    (
        7041,
        'WASTE_RESCUE_TORCH',
        2008,
        '焦火求援',
        'MERCHANT',
        '一支残破巡营火把还在冒烟，附近似乎有被困的外门弟子。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SAVE_TRAINEE', 'label', '营救外门弟子', 'risk', 18, 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1)))),
            JSON_OBJECT('code', 'ASK_ROUTE', 'label', '询问炎荒路线', 'risk', 4, 'reward', JSON_OBJECT('exp', 85, 'spiritStone', 18))
        ),
        10,
        1
    ),
    (
        7042,
        'WASTE_SENTINEL_SHADOW',
        2008,
        '巡卫残影',
        'CHANCE',
        '热风里时常浮出一队旧巡卫残影，像是在守着早就烧毁的边界。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'FOLLOW_SHADOW', 'label', '顺着残影前进', 'risk', 34, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CHARRED_BONE_ARMGUARD', 'quantity', 1)))),
            JSON_OBJECT('code', 'OBSERVE_PATROL', 'label', '记录巡卫步点', 'risk', 10, 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 28))
        ),
        8,
        1
    ),
    (
        7043,
        'RUINS_CORE_LIGHT_FILAMENT',
        2005,
        '丹光细缕',
        'GATHER',
        '断碑深处有几缕金色丹光沿着裂纹流动，灵压不强，却会牵动初成金丹的气机。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'COLLECT_FILAMENT', 'label', '收拢丹光细缕', 'risk', 26, 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1)))),
            JSON_OBJECT('code', 'STEADY_BREATH', 'label', '先稳住灵压', 'risk', 12, 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 38))
        ),
        8,
        1
    ),
    (
        7044,
        'RUINS_CORE_PRESSURE_TRACE',
        2005,
        '金影压痕',
        'RISK',
        '照影台外围的石阶上压着一圈浅浅金痕，像是丹光照影曾在此试探过来人灵压。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'WITHSTAND_TRACE', 'label', '硬接压痕试炼', 'risk', 44, 'reward', JSON_OBJECT('exp', 260, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PRESSURE_PILL', 'quantity', 1)))),
            JSON_OBJECT('code', 'READ_PRESSURE_FLOW', 'label', '读出灵压走向', 'risk', 18, 'reward', JSON_OBJECT('exp', 185, 'spiritStone', 54))
        ),
        6,
        1
    ),
    (
        7045,
        'RUINS_DAIS_SWORD_MARK',
        2005,
        '台边剑痕',
        'CHANCE',
        '照影台边缘有一道新近浮出的剑痕，丹光和残碑剑意在裂口处彼此牵引。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'TRACE_SWORD_MARK', 'label', '循剑痕引光', 'risk', 32, 'reward', JSON_OBJECT('exp', 220, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1)))),
            JSON_OBJECT('code', 'COPY_DAIS_MARK', 'label', '临摹台边纹路', 'risk', 10, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
        ),
        5,
        1
    ),
    (
        7046,
        'RUINS_PATTERN_INK_POOL',
        2005,
        '墨纹浅池',
        'GATHER',
        '照影台侧面的碎石坑里积着一层淡黑灵液，潮灵墨气息和丹光余纹在水面上缓慢分开。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SKIM_PATTERN_INK', 'label', '撇取墨纹灵液', 'risk', 24, 'reward', JSON_OBJECT('exp', 185, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
            JSON_OBJECT('code', 'SETTLE_LIGHT_DUST', 'label', '沉降丹光细尘', 'risk', 30, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
        ),
        5,
        1
    ),
    (
        7047,
        'RUINS_SETTLED_CHARM_RUBBING',
        2005,
        '定佩拓痕',
        'CHANCE',
        '一块断碑背面留下了护符压过的浅痕，像是有人曾在这里用丹纹定佩校准过灵压回潮。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'RUB_SETTLED_CHARM_TRACE', 'label', '拓下定佩痕路', 'risk', 18, 'reward', JSON_OBJECT('exp', 195, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
            JSON_OBJECT('code', 'FOLLOW_RETURNING_PRESSURE', 'label', '顺着回压推演', 'risk', 36, 'reward', JSON_OBJECT('exp', 235, 'spiritStone', 58))
        ),
        4,
        1
    ),
    (
        7048,
        'MARKET_PATTERN_INK_QUOTE',
        2001,
        '丹纹墨价',
        'MERCHANT',
        '青云坊的墨铺把清溪咸灵墨、照影丹纹残拓和近期回潮行情写在一张窄木牌上，懂行的修士可以用少量灵石换到可用材料。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CHECK_PATTERN_INK_QUOTE', 'label', '核对潮墨行情', 'risk', 0, 'reward', JSON_OBJECT('exp', 95, 'spiritStone', 22)),
            JSON_OBJECT('code', 'TRADE_FOR_PATTERN_INK', 'label', '换取一份潮墨', 'costSpiritStone', 32, 'risk', 0, 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
        ),
        6,
        1
    ),
    (
        7049,
        'MARKET_PATTERN_LEDGER_REVIEW',
        2001,
        '墨账复核',
        'MERCHANT',
        '青云坊墨铺按新归档的丹纹墨账拆出几张小票，正请过路修士复核潮墨、残拓和符摊用量是否对得上。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'RECHECK_LEDGER_LINES', 'label', '复核墨账小票', 'risk', 0, 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 30)),
            JSON_OBJECT('code', 'BUY_LEDGER_INK_SAMPLE', 'label', '按账价取一份墨样', 'costSpiritStone', 38, 'risk', 0, 'reward', JSON_OBJECT('exp', 118, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
        ),
        4,
        1
    ),
    (
        7052,
        'FIELD_DEW_POUCH',
        2002,
        '清露药囊',
        'GATHER',
        '灵田水阵旁挂着几只收露药囊，里面的清露尚未入炉，适合直接调成低阶补给。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'FILTER_WARM_DEW', 'label', '滤出温玉露', 'risk', 6, 'reward', JSON_OBJECT('exp', 55, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1)))),
            JSON_OBJECT('code', 'STABILIZE_CLEAR_PILL', 'label', '稳火调清灵丹', 'risk', 18, 'reward', JSON_OBJECT('exp', 85, 'spiritStone', 12, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))))
        ),
        9,
        1
    ),
    (
        7053,
        'MINE_SWORD_BLANK_SLOT',
        2007,
        '剑坯矿槽',
        'GATHER',
        '矿道旧槽里还卡着几段粗糙剑坯，黑铁矿气和残碑剑意被压在同一道槽痕中。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SORT_SWORD_BLANKS', 'label', '筛拣剑坯', 'risk', 12, 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2)))),
            JSON_OBJECT('code', 'PRY_SHARP_FRAGMENT', 'label', '撬出锋意碎片', 'risk', 26, 'reward', JSON_OBJECT('exp', 145, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
        ),
        7,
        1
    ),
    (
        7054,
        'MINE_SWORD_SIGIL_RETURN_SLOT',
        2007,
        '矿槽回印旧路',
        'GATHER',
        '佩印复校后的剑印靠近旧矿槽时微微发热，槽底黑铁矿气与遗迹剑片残注重新浮出，可以复测温锋剑留下的回印痕路。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CHECK_RETURN_SLOT', 'label', '核对回印旧槽', 'risk', 16, 'reward', JSON_OBJECT('exp', 125, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
            JSON_OBJECT('code', 'SETTLE_SIGIL_TRACE', 'label', '沉定剑印回痕', 'risk', 30, 'reward', JSON_OBJECT('exp', 165, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
        ),
        6,
        1
    ),
    (
        7055,
        'MINE_JADE_MARROW_SEAM',
        2007,
        '无垢玉髓矿缝',
        'GATHER',
        '黑石矿脉深处裂开一线温润白光，玉髓被地气裹住，取出时需要稳住矿压。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CUT_JADE_MARROW', 'label', '剥取玉髓', 'risk', 34, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'PURE_JADE_MARROW', 'quantity', 1)))),
            JSON_OBJECT('code', 'MARK_MARROW_SEAM', 'label', '标记矿缝', 'risk', 12, 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 42))
        ),
        4,
        1
    ),
    (
        7056,
        'WASTE_LIGHTNING_SCAR',
        2008,
        '雷痕焦脊',
        'RISK',
        '炎荒外缘有一道新裂开的焦脊，残雷在骨灰下游走，偶尔凝出髓光。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'DRAW_LIGHTNING_MARROW', 'label', '牵出雷劫髓', 'risk', 46, 'reward', JSON_OBJECT('exp', 280, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LIGHTNING_MARROW', 'quantity', 1)))),
            JSON_OBJECT('code', 'GROUND_THUNDER_TRACE', 'label', '导散残雷', 'risk', 24, 'reward', JSON_OBJECT('exp', 180, 'spiritStone', 58))
        ),
        3,
        1
    ),
    (
        7057,
        'FERRY_ICE_CORE_COLD_POOL',
        2006,
        '寒潭冰核',
        'GATHER',
        '清溪支流尽头有一汪寒潭，潭底蓝白灵核随水脉缓慢转动。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'DIVE_FOR_ICE_CORE', 'label', '潜取玄冰灵核', 'risk', 42, 'reward', JSON_OBJECT('exp', 250, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MYSTIC_ICE_CORE', 'quantity', 1)))),
            JSON_OBJECT('code', 'SAMPLE_COLD_WATER', 'label', '采集寒潭水样', 'risk', 16, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))))
        ),
        3,
        1
    ),
    (
        7058,
        'RUINS_CREATION_DEW_POOL',
        2005,
        '造化灵液浅池',
        'HIDDEN',
        '断碑背面的浅池偶尔浮出青金色灵液，像是丹光与草木生机在此交汇。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SKIM_CREATION_DEW', 'label', '撇取造化灵液', 'risk', 38, 'reward', JSON_OBJECT('exp', 260, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CREATION_SPIRIT_DEW', 'quantity', 1)))),
            JSON_OBJECT('code', 'SETTLE_DEW_RIPPLE', 'label', '沉降灵液波纹', 'risk', 18, 'reward', JSON_OBJECT('exp', 180, 'spiritStone', 60))
        ),
        3,
        1
    ),
    (
        7059,
        'RUINS_FIVE_ELEMENT_ORIGIN',
        2005,
        '五行本源裂隙',
        'RISK',
        '遗迹深层五色裂隙短暂张开，金木水火土的本源灵机在裂隙边缘凝成小块晶砂。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CONDENSE_ORIGIN', 'label', '凝取五行本源', 'risk', 48, 'reward', JSON_OBJECT('exp', 320, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIVE_ELEMENT_ORIGIN', 'quantity', 1)))),
            JSON_OBJECT('code', 'READ_ORIGIN_FLOW', 'label', '辨认本源流向', 'risk', 22, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
        ),
        2,
        1
    )
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8001, 'FIELD_WALKER', '灵田初行', 'COMMON', JSON_OBJECT('hp', 6), '完成首次区域探索', 1),
    (8002, 'DEMON_HUNTER_INITIATE', '斩妖入门', 'UNCOMMON', JSON_OBJECT('attack', 2), '赢得首次 NPC 战斗', 1),
    (8003, 'PILL_TASTER', '识丹小成', 'COMMON', JSON_OBJECT('mp', 8), '首次服用丹药并承受丹毒', 1),
    (8004, 'REALM_BREAKER', '破境者', 'RARE', JSON_OBJECT('attack', 3, 'defense', 2), '完成一次境界突破尝试', 1),
    (8005, 'MANTRA_SEEKER', '问诀人', 'UNCOMMON', JSON_OBJECT('mp', 10), '学习或升级一次功法', 1),
    (8006, 'GEAR_BEARER', '披甲修士', 'UNCOMMON', JSON_OBJECT('defense', 2, 'hp', 8), '首次穿戴装备', 1),
    (8007, 'FORGE_HAND', '淬器手', 'RARE', JSON_OBJECT('attack', 2, 'defense', 2), '首次强化已穿戴装备', 1),
    (8008, 'SECT_CONTRIBUTOR', '宗门执事', 'RARE', JSON_OBJECT('hp', 10, 'mp', 10), '累计获得 50 点宗门贡献', 1),
    (8009, 'HIDDEN_CHANCE_FINDER', '机缘窥见者', 'RARE', JSON_OBJECT('mp', 12, 'defense', 1), '完成一次隐藏奇遇探索', 1),
    (8010, 'RUINS_WALKER', '遗迹行者', 'RARE', JSON_OBJECT('hp', 12, 'attack', 1), '在上古遗迹完成三次探索', 1),
    (8011, 'RARE_TREASURE_HOLDER', '奇珍入匣', 'EPIC', JSON_OBJECT('attack', 3, 'mp', 12), '探索获得一件稀有装备奖励', 1),
    (8012, 'FERRY_TIDE_LISTENER', '渡口听潮', 'UNCOMMON', JSON_OBJECT('mp', 8, 'defense', 1), '在清溪渡口完成三次探索', 1),
    (8013, 'MINE_MARKER_KEEPER', '矿脉备案人', 'RARE', JSON_OBJECT('defense', 3, 'hp', 8), '发现并登记矿脉线索', 1),
    (8014, 'FLAME_WASTE_TRIALIST', '荒骨试胆', 'RARE', JSON_OBJECT('attack', 2, 'hp', 14), '在炎荒外缘取得火骨样本', 1),
    (8015, 'SECRET_REALM_INITIATE', '入境探幽', 'UNCOMMON', JSON_OBJECT('mp', 10, 'hp', 6), '完成三次秘境推进', 1),
    (8016, 'WATER_REALM_KEEPER', '水府听澜', 'RARE', JSON_OBJECT('mp', 14, 'defense', 2), '结算清溪水府', 1),
    (8017, 'FLAME_CRYPT_BREAKER', '炎窟破骨', 'EPIC', JSON_OBJECT('attack', 3, 'hp', 18), '结算炎骨窟', 1),
    (8018, 'SUPPLY_ALCHEMIST', '备丹小成', 'UNCOMMON', JSON_OBJECT('mp', 9, 'defense', 1), '完成两次副业炼制', 1),
    (8019, 'VEIN_STEADY_HAND', '固脉匠手', 'RARE', JSON_OBJECT('mp', 12, 'hp', 10), '炼制固脉丹或溪玉符坠', 1),
    (8020, 'LEDGER_KEEPER', '补给记档', 'UNCOMMON', JSON_OBJECT('mp', 6, 'attack', 1), '完成补给札记事件链', 1),
    (8021, 'TIDE_SHAPER', '潮路匠人', 'UNCOMMON', JSON_OBJECT('mp', 6, 'defense', 1), '完成渡口与水路补给相关事件', 1),
    (8022, 'VEIN_MARKER', '脉石标记者', 'RARE', JSON_OBJECT('defense', 3, 'hp', 8), '完成黑石矿脉相关事件', 1),
    (8023, 'TIDE_BLADE_CHECKER', '潮刃试手', 'UNCOMMON', JSON_OBJECT('attack', 1, 'mp', 6), '学会并使用水系过渡技能', 1),
    (8024, 'ASH_WASTE_SCOUT', '灰荒探路人', 'RARE', JSON_OBJECT('hp', 12, 'defense', 2), '完成炎荒灰骨相关探索', 1),
    (8025, 'EMBER_EDGE_DISCIPLE', '烬刃初成', 'RARE', JSON_OBJECT('attack', 3, 'mp', 8), '学会筑基火行过渡技能', 1),
    (8026, 'CHARRED_BONE_WARDEN', '焦骨守卫者', 'EPIC', JSON_OBJECT('hp', 18, 'defense', 3), '击破炎荒焦骨巡卫或完成焦骨臂甲炼制', 1),
    (8027, 'ASH_VAULT_BREAKER', '熔窟破灰', 'EPIC', JSON_OBJECT('attack', 3, 'defense', 2, 'hp', 12), '结算灰烬熔窟', 1),
    (8028, 'ASH_HEARTH_KEEPER', '守炉定息', 'EPIC', JSON_OBJECT('mp', 16, 'defense', 3), '炼制熔窟定息丹', 1),
    (8029, 'CORE_SEED_GUIDE', '凝丹引路', 'EPIC', JSON_OBJECT('mp', 18, 'attack', 2), '炼制凝丹引', 1),
    (8030, 'CORE_LIGHT_WITNESS', '照影见丹', 'EPIC', JSON_OBJECT('mp', 20, 'defense', 2), '结算金丹照影台', 1),
    (8031, 'CORE_PRESSURE_STEADY', '丹压初稳', 'EPIC', JSON_OBJECT('mp', 22, 'defense', 2), '炼制丹压丸', 1),
    (8032, 'CORE_LIGHT_DUELIST', '照影定丹', 'EPIC', JSON_OBJECT('attack', 3, 'mp', 18), '击败丹光照影', 1),
    (8033, 'CORE_LIGHT_SMITH', '丹光铸锋', 'EPIC', JSON_OBJECT('attack', 4, 'mp', 14), '锻造丹光小剑', 1),
    (8034, 'CORE_LIGHT_EDGE_KEEPER', '试锋守光', 'EPIC', JSON_OBJECT('attack', 3, 'defense', 2, 'mp', 12), '完成丹光试锋长期派遣', 1),
    (8035, 'CORE_LIGHT_PATHFINDER', '照影寻纹', 'EPIC', JSON_OBJECT('mp', 16, 'attack', 2, 'defense', 1), '在断碑遗迹追索照影台外围丹光', 1),
    (8036, 'CORE_LIGHT_CLUE_KEEPER', '丹纹引路', 'EPIC', JSON_OBJECT('mp', 18, 'attack', 2, 'defense', 2), '完成丹光照影线索事件链', 1),
    (8037, 'CORE_PATTERN_INSCRIBER', '丹纹入符', 'EPIC', JSON_OBJECT('mp', 18, 'defense', 3, 'attack', 1), '绘制丹纹护符', 1),
    (8038, 'CORE_PATTERN_TRACER', '丹纹复描', 'EPIC', JSON_OBJECT('mp', 14, 'defense', 3), '完成丹纹复描长期派遣', 1),
    (8039, 'CORE_PATTERN_GUARDIAN', '丹纹护身', 'EPIC', JSON_OBJECT('mp', 16, 'defense', 4), '掌握丹纹护身', 1),
    (8040, 'CORE_PATTERN_BREAKER', '破纹定影', 'EPIC', JSON_OBJECT('attack', 3, 'defense', 3, 'mp', 14), '击败丹纹守影', 1),
    (8041, 'CORE_PATTERN_WARDER', '守影定纹', 'EPIC', JSON_OBJECT('defense', 4, 'mp', 16), '完成守影定纹长期派遣', 1),
    (8042, 'CORE_PATTERN_CORRIDOR_KEEPER', '回廊定纹', 'EPIC', JSON_OBJECT('defense', 4, 'mp', 18, 'attack', 1), '完成丹纹回廊事件链', 1),
    (8043, 'CORE_PATTERN_TUNER', '回廊调纹', 'EPIC', JSON_OBJECT('defense', 3, 'mp', 20, 'attack', 1), '完成回廊调纹长期派遣', 1),
    (8044, 'CORE_PATTERN_SETTLER', '丹纹定佩', 'EPIC', JSON_OBJECT('defense', 4, 'mp', 22, 'attack', 2), '重调丹纹定佩', 1),
    (8045, 'CORE_PATTERN_CHARM_KEEPER', '定佩温养', 'EPIC', JSON_OBJECT('defense', 4, 'mp', 24, 'attack', 1), '完成定佩温养长期派遣', 1),
    (8046, 'CORE_PATTERN_CHARM_PATROLLER', '定佩巡纹', 'EPIC', JSON_OBJECT('defense', 5, 'mp', 24, 'attack', 1), '完成定佩巡纹长期派遣', 1),
    (8047, 'CORE_PATTERN_REFLOW_KEEPER', '丹纹回息', 'EPIC', JSON_OBJECT('mp', 24, 'defense', 4), '掌握丹纹回息', 1),
    (8048, 'PATTERN_INK_QUOTE_KEEPER', '墨价记名', 'RARE', JSON_OBJECT('mp', 10, 'defense', 2), '在青云坊换取丹纹潮墨', 1),
    (8049, 'PATTERN_LEDGER_KEEPER', '墨账执笔', 'RARE', JSON_OBJECT('mp', 12, 'defense', 2), '完成青云墨账事件链', 1),
    (8050, 'LEDGER_REVIEWER', '墨账校手', 'RARE', JSON_OBJECT('mp', 10, 'defense', 2), '完成青云墨账复核', 1),
    (8051, 'TIDEWARD_STOCKER', '避潮备药', 'UNCOMMON', JSON_OBJECT('mp', 8, 'defense', 1), '在清溪渡口购入避潮丹', 1),
    (8052, 'BRACER_CACHE_KEEPER', '护脉匣手', 'UNCOMMON', JSON_OBJECT('defense', 2, 'hp', 8), '在黑石矿脉护脉残匣中撬取铁脉心', 1),
    (8053, 'BONE_CACHE_BREAKER', '焦骨匣手', 'UNCOMMON', JSON_OBJECT('defense', 2, 'hp', 10), '在炎荒外缘焦骨藏匣中取出焦骨板', 1),
    (8054, 'FIELD_DEW_KEEPER', '清露匣手', 'COMMON', JSON_OBJECT('mp', 6, 'defense', 1), '在灵田清露药囊中稳火调出清灵丹', 1),
    (8055, 'TIDEWARD_BREWER', '避潮丹手', 'UNCOMMON', JSON_OBJECT('mp', 8, 'hp', 6), '亲手炼制避潮丹', 1),
    (8056, 'STREAM_JADE_CHARMER', '溪玉坠手', 'UNCOMMON', JSON_OBJECT('mp', 8, 'defense', 1), '亲手绘制溪玉符坠', 1),
    (8057, 'VEIN_GUARD_BRACER_SMITH', '护脉匠手', 'RARE', JSON_OBJECT('hp', 12, 'defense', 2), '亲手锻造护脉腕甲', 1),
    (8058, 'ASH_GUARD_APOTHECARY', '灰脉药手', 'RARE', JSON_OBJECT('hp', 10, 'mp', 8), '亲手炼制灰骨护脉散', 1),
    (8059, 'ASH_BELL_FORGER', '灰铃铸手', 'RARE', JSON_OBJECT('mp', 12, 'defense', 2, 'attack', 1), '亲手锻造灰响铃', 1),
    (8060, 'ASH_BELL_KEEPER', '灰铃温炉', 'RARE', JSON_OBJECT('mp', 14, 'defense', 2), '完成灰响调炉长期派遣', 1),
    (8061, 'ASH_HEARTH_STEWARD', '熔窟守息', 'RARE', JSON_OBJECT('mp', 15, 'defense', 2), '完成熔窟定息长期派遣', 1),
    (8062, 'DAIS_SWORD_TRACER', '台痕引剑', 'RARE', JSON_OBJECT('attack', 2, 'mp', 10, 'defense', 1), '在金丹照影台循台边剑痕引出遗迹剑片', 1),
    (8063, 'CORE_PRESSURE_TRIALIST', '金痕试压', 'RARE', JSON_OBJECT('mp', 12, 'defense', 2), '在金丹照影台硬接金影压痕试炼', 1),
    (8064, 'PATTERN_INK_POOL_KEEPER', '浅池撇墨', 'RARE', JSON_OBJECT('mp', 12, 'defense', 2), '在金丹照影台侧面的墨纹浅池撇取墨纹灵液', 1),
    (8065, 'SETTLED_CHARM_RUBBING_KEEPER', '定佩拓痕', 'RARE', JSON_OBJECT('mp', 14, 'defense', 2), '在金丹照影台拓下丹纹定佩留下的回压痕路', 1),
    (8066, 'CORE_DAIS_PATROL_KEEPER', '台痕巡记', 'RARE', JSON_OBJECT('mp', 12, 'defense', 2), '完成宗门金丹照影台台边痕路巡记', 1),
    (8067, 'SECT_PATTERN_TALISMAN_BUYER', '宗坊护符', 'RARE', JSON_OBJECT('mp', 12, 'defense', 2), '在四级宗门商店兑换丹纹护符', 1),
    (8068, 'SECT_SHOP_BUYER', '宗坊采办', 'COMMON', JSON_OBJECT('mp', 4), '首次在宗门商店完成兑换', 1),
    (8069, 'CORE_PATTERN_TALISMAN_WEARER', '佩纹稳息', 'RARE', JSON_OBJECT('mp', 12, 'defense', 2), '首次佩戴丹纹护符稳住金丹回潮', 1),
    (8070, 'CORE_PATTERN_SETTLED_CHARM_WEARER', '定佩合息', 'EPIC', JSON_OBJECT('mp', 18, 'defense', 3), '首次佩戴丹纹定佩承住金丹回压', 1),
    (8071, 'CORE_LIGHT_CHARM_WEARER', '丹光护坠', 'RARE', JSON_OBJECT('mp', 10, 'defense', 1), '首次佩戴丹光符坠稳住金丹初潮', 1),
    (8072, 'CORE_LIGHT_SWORD_WIELDER', '丹光执锋', 'RARE', JSON_OBJECT('attack', 2, 'mp', 8), '首次装备丹光小剑收束金丹剑芒', 1),
    (8073, 'CORE_LIGHT_SWORD_FORGED_HAND', '丹光淬锋', 'RARE', JSON_OBJECT('attack', 3, 'mp', 8), '第一次强化丹光小剑，使剑芒更凝练', 1),
    (8074, 'MINE_SWORD_BLANK_TRACER', '矿槽引锋', 'RARE', JSON_OBJECT('attack', 2, 'defense', 1), '在黑石矿脉剑坯矿槽撬出锋意碎片', 1),
    (8075, 'SECT_MINE_SWORD_BLANK_KEEPER', '矿槽归宗', 'RARE', JSON_OBJECT('attack', 2, 'mp', 6), '完成宗门矿槽校验并交回剑坯样本', 1),
    (8076, 'MINE_SWORD_BLANK_TEMPERER', '剑坯温炉', 'RARE', JSON_OBJECT('attack', 2, 'defense', 1, 'mp', 6), '完成剑坯温养长期派遣', 1),
    (8077, 'MINE_SWORD_BLANK_EDGE_SMITH', '矿槽温锋', 'RARE', JSON_OBJECT('attack', 3, 'mp', 6), '亲手锻造矿槽温锋剑', 1),
    (8078, 'MINE_SWORD_BLANK_EDGE_WIELDER', '温锋执剑', 'RARE', JSON_OBJECT('attack', 2, 'mp', 6), '首次装备矿槽温锋剑', 1),
    (8079, 'MINE_SWORD_BLANK_EDGE_FORGED_HAND', '温锋初淬', 'RARE', JSON_OBJECT('attack', 3, 'defense', 1), '第一次强化矿槽温锋剑', 1),
    (8080, 'MINE_SWORD_TRIAL_BREAKER', '矿槽试剑', 'RARE', JSON_OBJECT('attack', 3, 'mp', 5), '以矿槽温锋剑后续战力击破矿槽试剑影', 1),
    (8081, 'MINE_SWORD_TRIAL_REFORGER', '试剑回炉', 'RARE', JSON_OBJECT('attack', 2, 'defense', 1, 'mp', 5), '完成矿槽试剑后的回炉复核', 1),
    (8082, 'SECT_MINE_SWORD_TRIAL_REVIEWER', '试剑归宗', 'RARE', JSON_OBJECT('attack', 2, 'mp', 7), '完成宗门矿槽试剑复核并归档回炉记录', 1),
    (8083, 'MINE_SWORD_TRIAL_DOSSIER_KEEPER', '试剑成卷', 'RARE', JSON_OBJECT('attack', 1, 'defense', 1, 'mp', 6), '完成矿槽试剑卷宗归档，把试剑回炉记录接回坊市材料循环', 1),
    (8084, 'MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST', '试剑留档', 'RARE', JSON_OBJECT('defense', 1, 'mp', 6), '把矿槽试剑卷宗备份送回宗门，方便后续弟子复核温锋剑记录', 1),
    (8085, 'SECT_MINE_SWORD_DOSSIER_SCRIBE', '卷宗抄手', 'RARE', JSON_OBJECT('defense', 1, 'mp', 7), '在宗门抄录矿槽试剑卷宗，把温锋剑记录留作后续弟子校验样本', 1),
    (8086, 'MINE_SWORD_DOSSIER_PROOFREADER', '校卷执笔', 'RARE', JSON_OBJECT('defense', 1, 'mp', 8), '完成试剑卷宗校样，把黑铁矿账和剑片残注校成可复用样本', 1),
    (8087, 'MINE_SWORD_DOSSIER_SIGIL_SMITH', '校样印手', 'RARE', JSON_OBJECT('attack', 1, 'defense', 1, 'mp', 8), '亲手把校样后的试剑卷宗封成筑基剑印', 1),
    (8088, 'MINE_SWORD_DOSSIER_SIGIL_WEARER', '佩印稳卷', 'RARE', JSON_OBJECT('defense', 1, 'mp', 8), '首次佩戴试剑校样剑印，把校样卷宗的剑意稳入护符位', 1),
    (8089, 'MINE_SWORD_DOSSIER_SIGIL_REVIEWER', '复印校手', 'RARE', JSON_OBJECT('defense', 1, 'mp', 9), '完成试剑剑印复校，把佩印后的黑铁矿账和咸灵墨痕重新对齐', 1),
    (8090, 'MINE_SWORD_SIGIL_RETURN_TRACER', '回印探槽', 'RARE', JSON_OBJECT('attack', 1, 'defense', 1, 'mp', 7), '佩印复校后回到黑石矿脉，完成矿槽回印复测并带回可登记的旧槽样本', 1),
    (8091, 'SECT_MINE_SWORD_SIGIL_FIELD_CLERK', '回印录手', 'RARE', JSON_OBJECT('defense', 1, 'mp', 8), '把矿槽回印样本登记进宗门矿槽卷宗，供后续弟子按样复测旧路', 1),
    (8092, 'MINE_SWORD_SIGIL_ANCHOR_KEEPER', '回印定槽', 'RARE', JSON_OBJECT('attack', 1, 'defense', 2, 'mp', 9), '完成回印定槽长期派遣，把剑印旧路压成可佩戴的定槽钉', 1),
    (8093, 'MINE_SWORD_SIGIL_ANCHOR_WEARER', '定槽佩钉', 'RARE', JSON_OBJECT('defense', 2, 'mp', 8), '首次佩戴回印定槽钉，让矿槽旧路中的温锋剑余意稳定回流', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8101, 'FIRST_EXPLORE', '初入山门', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1), JSON_OBJECT('exp', 60, 'spiritStone', 10), 'FIELD_WALKER', 1),
    (8102, 'FIRST_BATTLE_WIN', '初斩妖邪', 'BATTLE', JSON_OBJECT('actionType', 'BATTLE', 'targetCount', 1), JSON_OBJECT('exp', 90, 'spiritStone', 20), 'DEMON_HUNTER_INITIATE', 1),
    (8103, 'FIRST_PILL_USE', '丹火初试', 'USE_PILL', JSON_OBJECT('actionType', 'USE_PILL', 'targetCount', 1), JSON_OBJECT('exp', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))), 'PILL_TASTER', 1),
    (8104, 'FIRST_BREAKTHROUGH_ATTEMPT', '叩问关隘', 'BREAKTHROUGH', JSON_OBJECT('actionType', 'BREAKTHROUGH', 'targetCount', 1), JSON_OBJECT('exp', 120, 'spiritStone', 30), 'REALM_BREAKER', 1),
    (8105, 'FIRST_SKILL_STUDY', '初窥功法', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1), JSON_OBJECT('exp', 70, 'spiritStone', 15), 'MANTRA_SEEKER', 1),
    (8106, 'FIRST_EQUIP_ITEM', '披挂上阵', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1), JSON_OBJECT('exp', 80, 'spiritStone', 18), 'GEAR_BEARER', 1),
    (8107, 'FIRST_EQUIPMENT_UPGRADE', '炉火初鸣', 'UPGRADE_EQUIPMENT', JSON_OBJECT('actionType', 'UPGRADE_EQUIPMENT', 'targetCount', 1), JSON_OBJECT('exp', 100, 'spiritStone', 20), 'FORGE_HAND', 1),
    (8108, 'SECT_CONTRIBUTION_50', '宗门有功', 'SECT_CONTRIBUTION', JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 50), JSON_OBJECT('exp', 120, 'spiritStone', 25), 'SECT_CONTRIBUTOR', 1),
    (8109, 'FIRST_HIDDEN_ENCOUNTER', '雾里机缘', 'HIDDEN', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('eventType', 'HIDDEN', 'success', 'true')), JSON_OBJECT('exp', 120, 'spiritStone', 30), 'HIDDEN_CHANCE_FINDER', 1),
    (8110, 'ANCIENT_RUINS_COMPLETION', '踏遍遗迹', 'SECRET_REALM', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('regionId', '2005', 'success', 'true')), JSON_OBJECT('exp', 180, 'spiritStone', 40), 'RUINS_WALKER', 1),
    (8111, 'RARE_EXPLORE_TREASURE', '奇珍入手', 'RARE_DROP', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('rewardItem', 'RUIN_EDGE_SWORD', 'success', 'true')), JSON_OBJECT('exp', 160, 'spiritStone', 35), 'RARE_TREASURE_HOLDER', 1),
    (8112, 'QINGXI_FERRY_PROGRESS', '潮声入账', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('regionId', '2006', 'success', 'true')), JSON_OBJECT('exp', 120, 'spiritStone', 30, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))), 'FERRY_TIDE_LISTENER', 1),
    (8113, 'BLACKSTONE_MINE_CLUE', '矿脉归档', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('rewardItem', 'BLACK_IRON_ORE', 'success', 'true')), JSON_OBJECT('exp', 140, 'spiritStone', 35), 'MINE_MARKER_KEEPER', 1),
    (8114, 'FLAME_BONE_SAMPLE', '荒骨入囊', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('rewardItem', 'FIRE_BONE_CHIP', 'success', 'true')), JSON_OBJECT('exp', 170, 'spiritStone', 42), 'FLAME_WASTE_TRIALIST', 1),
    (8115, 'SECRET_REALM_STEPS_3', '入境三探', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 3, 'detail', JSON_OBJECT('action', 'ADVANCE')), JSON_OBJECT('exp', 160, 'spiritStone', 38, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1))), 'SECRET_REALM_INITIATE', 1),
    (8116, 'QINGXI_WATER_REALM_CLEAR', '水府归澜', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 1, 'detail', JSON_OBJECT('realmCode', 'QINGXI_WATER_REALM', 'action', 'CLAIM')), JSON_OBJECT('exp', 180, 'spiritStone', 45, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2))), 'WATER_REALM_KEEPER', 1),
    (8117, 'FLAME_BONE_CRYPT_CLEAR', '炎窟破骨', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 1, 'detail', JSON_OBJECT('realmCode', 'FLAME_BONE_CRYPT', 'action', 'CLAIM')), JSON_OBJECT('exp', 260, 'spiritStone', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1))), 'FLAME_CRYPT_BREAKER', 1),
    (8118, 'PROFESSION_SUPPLY_2', '备丹成例', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 2), JSON_OBJECT('exp', 130, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1))), 'SUPPLY_ALCHEMIST', 1),
    (8119, 'VEIN_STEADY_CRAFT', '固脉成器', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'VEIN_STABILIZING_PILL_RECIPE')), JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))), 'VEIN_STEADY_HAND', 1),
    (8120, 'SUPPLY_LEDGER_CHAIN', '补给札记', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('chainCode', 'SUPPLY_LEDGER_ROUTE')), JSON_OBJECT('exp', 170, 'spiritStone', 40), 'LEDGER_KEEPER', 1),
    (8121, 'FERRY_SUPPLY_ROUTE', '渡口补给', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 2, 'detail', JSON_OBJECT('regionId', '2006', 'success', 'true')), JSON_OBJECT('exp', 130, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'TIDE_SHAPER', 1),
    (8122, 'MINE_SUPPLY_ROUTE', '矿脉补给', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 2, 'detail', JSON_OBJECT('regionId', '2007', 'success', 'true')), JSON_OBJECT('exp', 150, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))), 'VEIN_MARKER', 1),
    (8123, 'WATER_NEEDLE_MASTERED', '潮刃成形', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1, 'detail', JSON_OBJECT('skillCode', 'WATER_NEEDLE')), JSON_OBJECT('exp', 95, 'spiritStone', 20), 'TIDE_BLADE_CHECKER', 1),
    (8124, 'ASH_WASTE_ROUTE', '灰荒路线', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 2, 'detail', JSON_OBJECT('regionId', '2008', 'success', 'true')), JSON_OBJECT('exp', 190, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))), 'ASH_WASTE_SCOUT', 1),
    (8125, 'EMBER_BLADE_MASTERED', '烬刃初试', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1, 'detail', JSON_OBJECT('skillCode', 'EMBER_BLADE')), JSON_OBJECT('exp', 130, 'spiritStone', 28), 'EMBER_EDGE_DISCIPLE', 1),
    (8126, 'CHARRED_BONE_CRAFT', '焦骨成甲', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CHARRED_BONE_ARMGUARD_RECIPE')), JSON_OBJECT('exp', 210, 'spiritStone', 52, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))), 'CHARRED_BONE_WARDEN', 1),
    (8127, 'ASH_REFINING_VAULT_CLEAR', '熔窟归灰', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 1, 'detail', JSON_OBJECT('realmCode', 'ASH_REFINING_VAULT', 'action', 'CLAIM')), JSON_OBJECT('exp', 320, 'spiritStone', 86, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1))), 'ASH_VAULT_BREAKER', 1),
    (8128, 'ASH_HEARTH_CRAFT', '守炉成器', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'VAULT_STILLNESS_PILL_RECIPE')), JSON_OBJECT('exp', 240, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))), 'ASH_HEARTH_KEEPER', 1),
    (8129, 'CORE_SEED_CRAFT', '凝丹有引', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CORE_SEED_PILL_RECIPE')), JSON_OBJECT('exp', 280, 'spiritStone', 78, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1))), 'CORE_SEED_GUIDE', 1),
    (8130, 'CORE_LIGHT_REALM_CLEAR', '照影初明', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 1, 'detail', JSON_OBJECT('realmCode', 'CORE_LIGHT_DAIS', 'action', 'CLAIM')), JSON_OBJECT('exp', 420, 'spiritStone', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_WITNESS', 1),
    (8131, 'CORE_PRESSURE_PILL_CRAFT', '丹压初稳', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CORE_PRESSURE_PILL_RECIPE')), JSON_OBJECT('exp', 360, 'spiritStone', 96, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PRESSURE_STEADY', 1),
    (8132, 'CORE_LIGHT_SHADE_WIN', '照影定丹', 'BATTLE', JSON_OBJECT('actionType', 'BATTLE', 'targetCount', 1, 'detail', JSON_OBJECT('npc', 'CORE_LIGHT_SHADE')), JSON_OBJECT('exp', 390, 'spiritStone', 108, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_DUELIST', 1),
    (8133, 'CORE_LIGHT_SWORD_CRAFT', '丹光铸锋', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CORE_LIGHT_SWORD_RECIPE')), JSON_OBJECT('exp', 410, 'spiritStone', 112, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_SMITH', 1),
    (8134, 'CORE_LIGHT_EDGE_TUNED', '试锋守光', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_LIGHT_EDGE_TUNING_240M')), JSON_OBJECT('exp', 360, 'spiritStone', 96, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_EDGE_KEEPER', 1),
    (8135, 'CORE_LIGHT_RUINS_ROUTE', '照影寻纹', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 2, 'detail', JSON_OBJECT('regionId', '2005', 'success', 'true', 'rewardItem', 'CORE_LIGHT_FRAGMENT')), JSON_OBJECT('exp', 340, 'spiritStone', 92, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_LIGHT_PATHFINDER', 1),
    (8136, 'CORE_LIGHT_CLUE_CHAIN', '丹纹引路', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('chainCode', 'CORE_LIGHT_CLUE')), JSON_OBJECT('exp', 380, 'spiritStone', 102, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_CLUE_KEEPER', 1),
    (8137, 'CORE_PATTERN_TALISMAN_CRAFT', '丹纹入符', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CORE_PATTERN_TALISMAN_RECIPE')), JSON_OBJECT('exp', 395, 'spiritStone', 106, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_PATTERN_INSCRIBER', 1),
    (8138, 'CORE_PATTERN_TRACING_DONE', '丹纹复描', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_TRACING_210M')), JSON_OBJECT('exp', 335, 'spiritStone', 88, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_PATTERN_TRACER', 1),
    (8139, 'CORE_PATTERN_GUARD_LEARNED', '丹纹护身', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1, 'detail', JSON_OBJECT('skillCode', 'CORE_PATTERN_GUARD')), JSON_OBJECT('exp', 360, 'spiritStone', 96, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_GUARDIAN', 1),
    (8140, 'CORE_PATTERN_WARDEN_WIN', '破纹定影', 'BATTLE', JSON_OBJECT('actionType', 'BATTLE', 'targetCount', 1, 'detail', JSON_OBJECT('npc', 'CORE_PATTERN_WARDEN')), JSON_OBJECT('exp', 420, 'spiritStone', 112, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_BREAKER', 1),
    (8141, 'CORE_PATTERN_WARDING_DONE', '守影定纹', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_WARDING_240M')), JSON_OBJECT('exp', 380, 'spiritStone', 104, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1))), 'CORE_PATTERN_WARDER', 1),
    (8142, 'CORE_PATTERN_CORRIDOR_CHAIN', '回廊定纹', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('chainCode', 'CORE_PATTERN_CORRIDOR')), JSON_OBJECT('exp', 410, 'spiritStone', 116, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_CORRIDOR_KEEPER', 1),
    (8143, 'CORE_PATTERN_CORRIDOR_TUNED', '回廊调纹', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_CORRIDOR_TUNING_240M')), JSON_OBJECT('exp', 400, 'spiritStone', 112, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_TUNER', 1),
    (8144, 'CORE_PATTERN_SETTLED_CHARM_CRAFT', '丹纹定佩', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CORE_PATTERN_SETTLED_CHARM_RECIPE')), JSON_OBJECT('exp', 430, 'spiritStone', 118, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_PATTERN_SETTLER', 1),
    (8145, 'CORE_PATTERN_CHARM_TEMPERED', '定佩温养', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M')), JSON_OBJECT('exp', 450, 'spiritStone', 126, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_CHARM_KEEPER', 1),
    (8146, 'CORE_PATTERN_CHARM_PATROLLED', '定佩巡纹', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_SETTLED_CHARM_PATROL_360M')), JSON_OBJECT('exp', 470, 'spiritStone', 132, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_PATTERN_CHARM_PATROLLER', 1),
    (8147, 'CORE_PATTERN_REFLOW_LEARNED', '丹纹回息', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1, 'detail', JSON_OBJECT('skillCode', 'CORE_PATTERN_REFLOW')), JSON_OBJECT('exp', 390, 'spiritStone', 104, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_PATTERN_REFLOW_KEEPER', 1),
    (8148, 'MARKET_PATTERN_INK_TRADED', '墨价入册', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'MARKET_PATTERN_INK_QUOTE', 'choice', 'TRADE_FOR_PATTERN_INK', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')), JSON_OBJECT('exp', 210, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'PATTERN_INK_QUOTE_KEEPER', 1),
    (8149, 'MARKET_PATTERN_LEDGER_DONE', '青云墨账', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('chainCode', 'MARKET_PATTERN_LEDGER', 'effect', 'MARKET', 'status', 'COMPLETED')), JSON_OBJECT('exp', 260, 'spiritStone', 72, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'PATTERN_LEDGER_KEEPER', 1),
    (8150, 'MARKET_PATTERN_LEDGER_REVIEWED', '墨账复核', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'MARKET_PATTERN_LEDGER_REVIEW', 'choice', 'BUY_LEDGER_INK_SAMPLE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')), JSON_OBJECT('exp', 230, 'spiritStone', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'LEDGER_REVIEWER', 1),
    (8151, 'FERRY_TIDEWARD_STOCKED', '避潮备药', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'FERRY_TIDEWARD_STOCK', 'choice', 'BUY_TIDEWARD_PILL', 'rewardItem', 'TIDEWARD_PILL', 'success', 'true')), JSON_OBJECT('exp', 170, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))), 'TIDEWARD_STOCKER', 1),
    (8152, 'MINE_BRACER_CACHE_OPENED', '铁心入匣', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'MINE_BRACER_CACHE', 'choice', 'PRY_VEIN_CORE', 'rewardItem', 'IRON_VEIN_CORE', 'success', 'true')), JSON_OBJECT('exp', 180, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))), 'BRACER_CACHE_KEEPER', 1),
    (8153, 'WASTE_BONE_CACHE_OPENED', '焦板入匣', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'WASTE_BONE_CACHE', 'choice', 'OPEN_CACHE', 'rewardItem', 'SCORCHED_BONE_PLATE', 'success', 'true')), JSON_OBJECT('exp', 200, 'spiritStone', 52, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))), 'BONE_CACHE_BREAKER', 1),
    (8154, 'FIELD_DEW_POUCH_STABILIZED', '清露成丹', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'FIELD_DEW_POUCH', 'choice', 'STABILIZE_CLEAR_PILL', 'rewardItem', 'CLEAR_TOXIN_PILL', 'success', 'true')), JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1))), 'FIELD_DEW_KEEPER', 1),
    (8155, 'TIDEWARD_PILL_CRAFTED', '潮丹入炉', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'TIDEWARD_PILL_RECIPE')), JSON_OBJECT('exp', 145, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))), 'TIDEWARD_BREWER', 1),
    (8156, 'STREAM_JADE_CHARM_CRAFTED', '溪玉成坠', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'STREAM_JADE_CHARM_RECIPE')), JSON_OBJECT('exp', 148, 'spiritStone', 35, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))), 'STREAM_JADE_CHARMER', 1),
    (8157, 'VEIN_GUARD_BRACER_CRAFTED', '护脉成甲', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'VEIN_GUARD_BRACER_RECIPE')), JSON_OBJECT('exp', 160, 'spiritStone', 38, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))), 'VEIN_GUARD_BRACER_SMITH', 1),
    (8158, 'ASH_GUARD_POWDER_CRAFTED', '灰散护脉', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'ASH_GUARD_POWDER_RECIPE')), JSON_OBJECT('exp', 185, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))), 'ASH_GUARD_APOTHECARY', 1),
    (8159, 'ASH_RESONANCE_BELL_CRAFTED', '灰铃定响', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'ASH_RESONANCE_BELL_RECIPE')), JSON_OBJECT('exp', 225, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))), 'ASH_BELL_FORGER', 1),
    (8160, 'ASH_BELL_TUNED', '灰响入炉', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'ASH_BELL_TUNING_180M')), JSON_OBJECT('exp', 235, 'spiritStone', 62, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))), 'ASH_BELL_KEEPER', 1),
    (8161, 'ASH_HEARTH_STILLED', '熔息入定', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'ASH_HEARTH_STILLNESS_180M')), JSON_OBJECT('exp', 230, 'spiritStone', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1))), 'ASH_HEARTH_STEWARD', 1),
    (8162, 'RUINS_DAIS_SWORD_MARK_TRACED', '台痕引锋', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'RUINS_DAIS_SWORD_MARK', 'choice', 'TRACE_SWORD_MARK', 'rewardItem', 'RUIN_SWORD_FRAGMENT', 'success', 'true')), JSON_OBJECT('exp', 300, 'spiritStone', 78, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'DAIS_SWORD_TRACER', 1),
    (8163, 'RUINS_CORE_PRESSURE_TRACE_WITHSTOOD', '金痕稳压', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'RUINS_CORE_PRESSURE_TRACE', 'choice', 'WITHSTAND_TRACE', 'rewardItem', 'CORE_PRESSURE_PILL', 'success', 'true')), JSON_OBJECT('exp', 320, 'spiritStone', 84, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_PRESSURE_TRIALIST', 1),
    (8164, 'RUINS_PATTERN_INK_POOL_SKIMMED', '浅池入墨', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'RUINS_PATTERN_INK_POOL', 'choice', 'SKIM_PATTERN_INK', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')), JSON_OBJECT('exp', 285, 'spiritStone', 74, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'PATTERN_INK_POOL_KEEPER', 1),
    (8165, 'RUINS_SETTLED_CHARM_RUBBING_COPIED', '定佩留痕', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'RUINS_SETTLED_CHARM_RUBBING', 'choice', 'RUB_SETTLED_CHARM_TRACE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')), JSON_OBJECT('exp', 295, 'spiritStone', 76, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'SETTLED_CHARM_RUBBING_KEEPER', 1),
    (8166, 'SECT_CORE_DAIS_PATROL_DONE', '台痕归宗', 'SECT_CONTRIBUTION', JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 70, 'detail', JSON_OBJECT('taskCode', 'SECT_CORE_DAIS_PATROL')), JSON_OBJECT('exp', 260, 'spiritStone', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_DAIS_PATROL_KEEPER', 1),
    (8167, 'SECT_CORE_PATTERN_TALISMAN_BOUGHT', '宗坊入符', 'SECT_SHOP_PURCHASE', JSON_OBJECT('actionType', 'SECT_SHOP_PURCHASE', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_PATTERN_TALISMAN')), JSON_OBJECT('exp', 240, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'SECT_PATTERN_TALISMAN_BUYER', 1),
    (8168, 'FIRST_SECT_SHOP_PURCHASE', '宗坊初兑', 'SECT_SHOP_PURCHASE', JSON_OBJECT('actionType', 'SECT_SHOP_PURCHASE', 'targetCount', 1), JSON_OBJECT('exp', 85, 'spiritStone', 18, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))), 'SECT_SHOP_BUYER', 1),
    (8169, 'CORE_PATTERN_TALISMAN_EQUIPPED', '佩纹稳息', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_PATTERN_TALISMAN')), JSON_OBJECT('exp', 260, 'spiritStone', 68), 'CORE_PATTERN_TALISMAN_WEARER', 1),
    (8170, 'CORE_PATTERN_SETTLED_CHARM_EQUIPPED', '定佩合息', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_PATTERN_SETTLED_CHARM')), JSON_OBJECT('exp', 320, 'spiritStone', 86), 'CORE_PATTERN_SETTLED_CHARM_WEARER', 1),
    (8171, 'CORE_LIGHT_CHARM_EQUIPPED', '丹光护坠', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_LIGHT_CHARM')), JSON_OBJECT('exp', 160, 'spiritStone', 38), 'CORE_LIGHT_CHARM_WEARER', 1),
    (8172, 'CORE_LIGHT_SWORD_EQUIPPED', '丹光执锋', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_LIGHT_SWORD')), JSON_OBJECT('exp', 210, 'spiritStone', 52), 'CORE_LIGHT_SWORD_WIELDER', 1),
    (8173, 'CORE_LIGHT_SWORD_UPGRADED', '丹光淬锋', 'UPGRADE_EQUIPMENT', JSON_OBJECT('actionType', 'UPGRADE_EQUIPMENT', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_LIGHT_SWORD')), JSON_OBJECT('exp', 250, 'spiritStone', 64), 'CORE_LIGHT_SWORD_FORGED_HAND', 1),
    (8174, 'MINE_SWORD_BLANK_FRAGMENT_PRIED', '矿槽引锋', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'MINE_SWORD_BLANK_SLOT', 'choice', 'PRY_SHARP_FRAGMENT', 'rewardItem', 'RUIN_SWORD_FRAGMENT', 'success', 'true')), JSON_OBJECT('exp', 205, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 'MINE_SWORD_BLANK_TRACER', 1),
    (8175, 'SECT_MINE_SWORD_BLANK_DONE', '矿槽归宗', 'SECT_CONTRIBUTION', JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 54, 'detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_BLANK')), JSON_OBJECT('exp', 205, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'SECT_MINE_SWORD_BLANK_KEEPER', 1),
    (8176, 'MINE_SWORD_BLANK_TEMPERED', '剑坯温炉', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_BLANK_TEMPERING_150M')), JSON_OBJECT('exp', 220, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_BLANK_TEMPERER', 1),
    (8177, 'MINE_SWORD_BLANK_EDGE_CRAFTED', '矿槽温锋', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'MINE_SWORD_BLANK_EDGE_RECIPE')), JSON_OBJECT('exp', 235, 'spiritStone', 62, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))), 'MINE_SWORD_BLANK_EDGE_SMITH', 1),
    (8178, 'MINE_SWORD_BLANK_EDGE_EQUIPPED', '温锋执剑', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'MINE_SWORD_BLANK_EDGE')), JSON_OBJECT('exp', 180, 'spiritStone', 46), 'MINE_SWORD_BLANK_EDGE_WIELDER', 1),
    (8179, 'MINE_SWORD_BLANK_EDGE_UPGRADED', '温锋初淬', 'UPGRADE_EQUIPMENT', JSON_OBJECT('actionType', 'UPGRADE_EQUIPMENT', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'MINE_SWORD_BLANK_EDGE')), JSON_OBJECT('exp', 205, 'spiritStone', 52), 'MINE_SWORD_BLANK_EDGE_FORGED_HAND', 1),
    (8180, 'MINE_SWORD_TRIAL_SHADE_WIN', '矿槽试剑', 'BATTLE', JSON_OBJECT('actionType', 'BATTLE', 'targetCount', 1, 'detail', JSON_OBJECT('npc', 'MINE_SWORD_TRIAL_SHADE')), JSON_OBJECT('exp', 235, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_TRIAL_BREAKER', 1),
    (8181, 'MINE_SWORD_TRIAL_REFORGED', '试剑回炉', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_TRIAL_REFORGE_120M')), JSON_OBJECT('exp', 215, 'spiritStone', 56, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_TRIAL_REFORGER', 1),
    (8182, 'SECT_MINE_SWORD_TRIAL_REVIEW_DONE', '试剑归宗', 'SECT_CONTRIBUTION', JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 58, 'detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_TRIAL_REVIEW')), JSON_OBJECT('exp', 220, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 'SECT_MINE_SWORD_TRIAL_REVIEWER', 1),
    (8183, 'MINE_SWORD_TRIAL_DOSSIER_FILED', '试剑成卷', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('chainCode', 'MINE_SWORD_TRIAL_DOSSIER', 'choice', 'FILE_TRIAL_DOSSIER', 'effect', 'MARKET', 'status', 'COMPLETED')), JSON_OBJECT('exp', 210, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_TRIAL_DOSSIER_KEEPER', 1),
    (8184, 'MINE_SWORD_TRIAL_DOSSIER_ARCHIVED', '试剑留档', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('chainCode', 'MINE_SWORD_TRIAL_DOSSIER', 'choice', 'SEND_COPY_TO_SECT', 'effect', 'SECT', 'status', 'COMPLETED')), JSON_OBJECT('exp', 185, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 'MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST', 1),
    (8185, 'SECT_MINE_SWORD_DOSSIER_COPIED', '卷宗抄录', 'SECT_CONTRIBUTION', JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 60, 'detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_DOSSIER_COPY')), JSON_OBJECT('exp', 205, 'spiritStone', 52, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'SECT_MINE_SWORD_DOSSIER_SCRIBE', 1),
    (8186, 'MINE_SWORD_DOSSIER_PROOFED', '卷宗校样', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_DOSSIER_PROOFING_180M')), JSON_OBJECT('exp', 225, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_DOSSIER_PROOFREADER', 1),
    (8187, 'MINE_SWORD_DOSSIER_SIGIL_CRAFTED', '校样成印', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'MINE_SWORD_DOSSIER_SIGIL_RECIPE')), JSON_OBJECT('exp', 230, 'spiritStone', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_DOSSIER_SIGIL_SMITH', 1),
    (8188, 'MINE_SWORD_DOSSIER_SIGIL_EQUIPPED', '佩印稳卷', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'MINE_SWORD_DOSSIER_SIGIL')), JSON_OBJECT('exp', 190, 'spiritStone', 48), 'MINE_SWORD_DOSSIER_SIGIL_WEARER', 1),
    (8189, 'MINE_SWORD_DOSSIER_SIGIL_REVIEWED', '剑印复校', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M')), JSON_OBJECT('exp', 235, 'spiritStone', 62, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'MINE_SWORD_DOSSIER_SIGIL_REVIEWER', 1),
    (8190, 'MINE_SWORD_SIGIL_RETURN_SLOT_SETTLED', '回印探槽', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'MINE_SWORD_SIGIL_RETURN_SLOT', 'choice', 'SETTLE_SIGIL_TRACE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')), JSON_OBJECT('exp', 220, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_SIGIL_RETURN_TRACER', 1),
    (8191, 'SECT_MINE_SWORD_SIGIL_FIELD_NOTE_DONE', '回印录样', 'SECT_CONTRIBUTION', JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 62, 'detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_SIGIL_FIELD_NOTE')), JSON_OBJECT('exp', 225, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 'SECT_MINE_SWORD_SIGIL_FIELD_CLERK', 1),
    (8192, 'MINE_SWORD_SIGIL_ANCHOR_DONE', '回印定槽', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_SIGIL_ANCHOR_240M')), JSON_OBJECT('exp', 245, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'MINE_SWORD_SIGIL_ANCHOR_KEEPER', 1),
    (8193, 'MINE_SWORD_SIGIL_ANCHOR_EQUIPPED', '定槽佩钉', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'MINE_SWORD_SIGIL_ANCHOR')), JSON_OBJECT('exp', 205, 'spiritStone', 52), 'MINE_SWORD_SIGIL_ANCHOR_WEARER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9001, 'SECT_FIELD_DUTY', '照看宗门灵田', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 80, 'spiritStone', 12, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))), 20, 1),
    (9002, 'SECT_PATROL_MIST', '巡查迷雾林边界', 'PATROL', JSON_OBJECT(), JSON_OBJECT('exp', 120, 'spiritStone', 20), 30, 1),
    (9003, 'SECT_DONATE_STONES', '上缴灵石供奉', 'DONATE', JSON_OBJECT('spiritStone', 30), JSON_OBJECT('exp', 50), 45, 1),
    (9004, 'SECT_FERRY_LEDGER', '整理渡口行情', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 95, 'spiritStone', 18, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))), 24, 1),
    (9005, 'SECT_MINE_SAMPLE', '上交矿脉样本', 'DONATE', JSON_OBJECT('spiritStone', 20), JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 38, 1),
    (9006, 'SECT_WASTE_PATROL', '炎荒外围巡查', 'PATROL', JSON_OBJECT(), JSON_OBJECT('exp', 150, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1))), 42, 1),
    (9007, 'SECT_SUPPLY_LEDGER', '清点炼制补给', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 120, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1))), 32, 1),
    (9008, 'SECT_VEIN_SAND_SAMPLE', '筛交脉纹石砂', 'DONATE', JSON_OBJECT('spiritStone', 24), JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))), 44, 1),
    (9009, 'SECT_TIDE_INK', '整理渡口咸墨', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 100, 'spiritStone', 20, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 28, 1),
    (9010, 'SECT_VEIN_CORE', '上交铁脉心', 'DONATE', JSON_OBJECT('spiritStone', 18), JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))), 42, 1),
    (9011, 'SECT_ASH_DUST', '呈交灰骨粉', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 140, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))), 36, 1),
    (9012, 'SECT_SCORCHED_PLATE', '上缴焦骨板', 'DONATE', JSON_OBJECT('spiritStone', 24), JSON_OBJECT('exp', 180, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))), 50, 1),
    (9013, 'SECT_CORE_LIGHT_NOTES', '护送丹光札记', 'SUPPORT', JSON_OBJECT('spiritStone', 36), JSON_OBJECT('exp', 220, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 62, 1),
    (9014, 'SECT_CORE_PATTERN_COPY', '校录照影丹纹', 'SUPPORT', JSON_OBJECT('spiritStone', 42), JSON_OBJECT('exp', 235, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 66, 1),
    (9015, 'SECT_CORE_PATTERN_TIDE_LOG', '巡记丹纹回潮', 'SUPPORT', JSON_OBJECT('spiritStone', 38), JSON_OBJECT('exp', 245, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2))), 68, 1),
    (9016, 'SECT_FIELD_DEW_POUCH', '整理清露药囊', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 95, 'spiritStone', 18, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))), 26, 1),
    (9017, 'SECT_CORE_DAIS_PATROL', '巡照台边痕路', 'SUPPORT', JSON_OBJECT('spiritStone', 40), JSON_OBJECT('exp', 250, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 70, 1),
    (9018, 'SECT_MINE_SWORD_BLANK', '校验矿槽剑坯', 'SUPPORT', JSON_OBJECT('spiritStone', 28), JSON_OBJECT('exp', 175, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 54, 1),
    (9019, 'SECT_MINE_SWORD_TRIAL_REVIEW', '复核矿槽试剑', 'SUPPORT', JSON_OBJECT('spiritStone', 30), JSON_OBJECT('exp', 185, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 58, 1),
    (9020, 'SECT_MINE_SWORD_DOSSIER_COPY', '抄录试剑卷宗', 'SUPPORT', JSON_OBJECT('spiritStone', 24), JSON_OBJECT('exp', 190, 'spiritStone', 38, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 60, 1),
    (9021, 'SECT_MINE_SWORD_SIGIL_FIELD_NOTE', '登记矿槽回印样本', 'SUPPORT', JSON_OBJECT('spiritStone', 26), JSON_OBJECT('exp', 200, 'spiritStone', 40, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 62, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9101, 1, 6002, 35, 5, 1),
    (9102, 1, 6006, 45, 3, 1),
    (9103, 1, 6101, 80, 1, 1),
    (9104, 2, 6010, 120, 2, 1),
    (9105, 1, 6011, 90, 2, 1),
    (9106, 1, 6106, 95, 1, 1),
    (9107, 2, 6107, 160, 1, 1),
    (9108, 1, 6015, 55, 4, 1),
    (9109, 2, 6109, 150, 1, 1),
    (9110, 1, 6019, 48, 4, 1),
    (9111, 2, 6020, 130, 2, 1),
    (9112, 2, 6021, 96, 2, 1),
    (9113, 2, 6110, 150, 1, 1),
    (9114, 2, 6022, 112, 2, 1),
    (9115, 3, 6023, 198, 1, 1),
    (9116, 3, 6024, 165, 1, 1),
    (9117, 3, 6111, 210, 1, 1),
    (9118, 3, 6112, 225, 1, 1),
    (9119, 4, 6029, 260, 1, 1),
    (9120, 4, 6028, 220, 2, 1),
    (9121, 4, 6116, 240, 1, 1),
    (9122, 3, 6031, 360, 1, 1),
    (9123, 3, 6032, 280, 1, 1),
    (9124, 3, 6034, 320, 1, 1),
    (9125, 4, 6036, 520, 1, 1),
    (9126, 4, 6038, 680, 1, 1)
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);

INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10001, 'DEEP_CULTIVATION_2H', '深度闭关', 'CULTIVATION', 120, JSON_OBJECT('spiritStone', 20), JSON_OBJECT('exp', 260, 'spiritStone', 20), 'CULTIVATION', 1),
    (10002, 'SPIRIT_FIELD_CARE_1H', '灵田培育', 'FIELD', 60, JSON_OBJECT(), JSON_OBJECT('exp', 80, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2))), 'FIELD', 1),
    (10003, 'ARTIFACT_WARMING_90M', '法宝温养', 'ARTIFACT', 90, JSON_OBJECT('spiritStone', 30), JSON_OBJECT('exp', 120, 'spiritStone', 35, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SMALL_SPIRIT_STONE_POUCH', 'quantity', 1))), 'ARTIFACT', 1),
    (10004, 'FERRY_LEDGER_45M', '渡口账册', 'FIELD', 45, JSON_OBJECT(), JSON_OBJECT('exp', 70, 'spiritStone', 22, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))), 'FIELD', 1),
    (10005, 'MINE_SURVEY_90M', '矿脉勘测', 'ARTIFACT', 90, JSON_OBJECT('spiritStone', 18), JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2))), 'ARTIFACT', 1),
    (10006, 'WASTE_PATROL_120M', '炎荒巡守', 'CULTIVATION', 120, JSON_OBJECT('spiritStone', 35), JSON_OBJECT('exp', 190, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1))), 'CULTIVATION', 1),
    (10007, 'SUPPLY_BREWING_75M', '补给温炼', 'FIELD', 75, JSON_OBJECT('spiritStone', 12), JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))), 'FIELD', 1),
    (10008, 'VEIN_SAND_SCREEN_100M', '石砂筛炼', 'ARTIFACT', 100, JSON_OBJECT('spiritStone', 24), JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 2))), 'ARTIFACT', 1),
    (10009, 'TIDE_INK_MIX_60M', '潮墨调制', 'FIELD', 60, JSON_OBJECT('spiritStone', 10), JSON_OBJECT('exp', 90, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'FIELD', 1),
    (10010, 'VEIN_CORE_FORGE_90M', '铁脉锻核', 'ARTIFACT', 90, JSON_OBJECT('spiritStone', 20), JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))), 'ARTIFACT', 1),
    (10011, 'ASH_BONE_SORT_120M', '灰骨筛拣', 'FIELD', 120, JSON_OBJECT('spiritStone', 26), JSON_OBJECT('exp', 165, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))), 'FIELD', 1),
    (10012, 'SCORCHED_PLATE_QUENCH_150M', '焦骨淬板', 'ARTIFACT', 150, JSON_OBJECT('spiritStone', 42), JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))), 'ARTIFACT', 1),
    (10022, 'MINE_SWORD_BLANK_TEMPERING_150M', '剑坯温养', 'ARTIFACT', 150, JSON_OBJECT('spiritStone', 48), JSON_OBJECT('exp', 225, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'ARTIFACT', 1),
    (10023, 'MINE_SWORD_TRIAL_REFORGE_120M', '试剑回炉', 'ARTIFACT', 120, JSON_OBJECT('spiritStone', 42), JSON_OBJECT('exp', 210, 'spiritStone', 22, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 'ARTIFACT', 1),
    (10024, 'MINE_SWORD_DOSSIER_PROOFING_180M', '试剑卷宗校样', 'ARTIFACT', 180, JSON_OBJECT('spiritStone', 52), JSON_OBJECT('exp', 235, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'ARTIFACT', 1),
    (10025, 'MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M', '试剑剑印复校', 'TALISMAN', 210, JSON_OBJECT('spiritStone', 56), JSON_OBJECT('exp', 245, 'spiritStone', 30, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 'TALISMAN', 1),
    (10026, 'MINE_SWORD_SIGIL_ANCHOR_240M', '回印定槽', 'TALISMAN', 240, JSON_OBJECT('spiritStone', 62), JSON_OBJECT('exp', 260, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_SIGIL_ANCHOR', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'TALISMAN', 1),
    (10013, 'ASH_HEARTH_STILLNESS_180M', '熔窟定息', 'CULTIVATION', 180, JSON_OBJECT('spiritStone', 58), JSON_OBJECT('exp', 260, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))), 'CULTIVATION', 1),
    (10014, 'ASH_BELL_TUNING_180M', '灰响调炉', 'ARTIFACT', 180, JSON_OBJECT('spiritStone', 64), JSON_OBJECT('exp', 250, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))), 'ARTIFACT', 1),
    (10015, 'CORE_LIGHT_TEMPERING_240M', '金丹照影温养', 'CULTIVATION', 240, JSON_OBJECT('spiritStone', 86), JSON_OBJECT('exp', 360, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CULTIVATION', 1),
    (10016, 'CORE_LIGHT_EDGE_TUNING_240M', '丹光试锋', 'ARTIFACT', 240, JSON_OBJECT('spiritStone', 92), JSON_OBJECT('exp', 345, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'ARTIFACT', 1),
    (10017, 'CORE_PATTERN_TRACING_210M', '丹纹复描', 'TALISMAN', 210, JSON_OBJECT('spiritStone', 78), JSON_OBJECT('exp', 320, 'spiritStone', 38, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'TALISMAN', 1),
    (10018, 'CORE_PATTERN_WARDING_240M', '守影定纹', 'TALISMAN', 240, JSON_OBJECT('spiritStone', 96), JSON_OBJECT('exp', 360, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1))), 'TALISMAN', 1),
    (10019, 'CORE_PATTERN_CORRIDOR_TUNING_240M', '回廊调纹', 'TALISMAN', 240, JSON_OBJECT('spiritStone', 104), JSON_OBJECT('exp', 375, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'TALISMAN', 1),
    (10020, 'CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M', '定佩温养', 'TALISMAN', 300, JSON_OBJECT('spiritStone', 116), JSON_OBJECT('exp', 405, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2))), 'TALISMAN', 1),
    (10021, 'CORE_PATTERN_SETTLED_CHARM_PATROL_360M', '定佩巡纹', 'TALISMAN', 360, JSON_OBJECT('spiritStone', 128), JSON_OBJECT('exp', 430, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'TALISMAN', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    duration_minutes = VALUES(duration_minutes),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    slot_type = VALUES(slot_type),
    enabled = VALUES(enabled);

INSERT INTO facility_template (id, code, name, facility_type, max_level, base_slot_count, upgrade_cost_json, effect_json, description, enabled)
VALUES
    (11001, 'CAVE_DWELLING', '洞府', 'CULTIVATION', 5, 1, JSON_OBJECT('1', JSON_OBJECT('spiritStone', 40), '2', JSON_OBJECT('spiritStone', 120), '3', JSON_OBJECT('spiritStone', 260), '4', JSON_OBJECT('spiritStone', 520), '5', JSON_OBJECT('spiritStone', 900)), JSON_OBJECT('cultivationBonusPercent', JSON_OBJECT('1', 5, '2', 9, '3', 14, '4', 20, '5', 28)), '布置聚灵阵，提升闭关收益，并解锁深度闭关派遣。', 1),
    (11002, 'SPIRIT_FIELD', '灵田', 'FIELD', 5, 1, JSON_OBJECT('1', JSON_OBJECT('spiritStone', 30), '2', JSON_OBJECT('spiritStone', 90), '3', JSON_OBJECT('spiritStone', 220), '4', JSON_OBJECT('spiritStone', 480), '5', JSON_OBJECT('spiritStone', 820)), JSON_OBJECT('taskRewardBonusPercent', JSON_OBJECT('1', 0, '2', 5, '3', 10, '4', 16, '5', 24)), '开辟小药园，解锁灵田培育派遣，后续可扩展种植。', 1),
    (11003, 'FORGING_BENCH', '炼器台', 'ARTIFACT', 5, 1, JSON_OBJECT('1', JSON_OBJECT('spiritStone', 50), '2', JSON_OBJECT('spiritStone', 140), '3', JSON_OBJECT('spiritStone', 300), '4', JSON_OBJECT('spiritStone', 600), '5', JSON_OBJECT('spiritStone', 980)), JSON_OBJECT('repairDiscountPercent', JSON_OBJECT('1', 0, '2', 5, '3', 10, '4', 15, '5', 20)), '安置炼器炉与温养阵，解锁法宝温养派遣。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    facility_type = VALUES(facility_type),
    max_level = VALUES(max_level),
    base_slot_count = VALUES(base_slot_count),
    upgrade_cost_json = VALUES(upgrade_cost_json),
    effect_json = VALUES(effect_json),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO facility_task (id, facility_code, long_task_template_code, required_level, enabled)
VALUES
    (11101, 'CAVE_DWELLING', 'DEEP_CULTIVATION_2H', 1, 1),
    (11102, 'SPIRIT_FIELD', 'SPIRIT_FIELD_CARE_1H', 1, 1),
    (11103, 'FORGING_BENCH', 'ARTIFACT_WARMING_90M', 1, 1),
    (11104, 'SPIRIT_FIELD', 'FERRY_LEDGER_45M', 2, 1),
    (11105, 'FORGING_BENCH', 'MINE_SURVEY_90M', 2, 1),
    (11106, 'CAVE_DWELLING', 'WASTE_PATROL_120M', 3, 1),
    (11107, 'SPIRIT_FIELD', 'SUPPLY_BREWING_75M', 2, 1),
    (11108, 'FORGING_BENCH', 'VEIN_SAND_SCREEN_100M', 2, 1),
    (11109, 'SPIRIT_FIELD', 'TIDE_INK_MIX_60M', 2, 1),
    (11110, 'FORGING_BENCH', 'VEIN_CORE_FORGE_90M', 2, 1),
    (11111, 'SPIRIT_FIELD', 'ASH_BONE_SORT_120M', 3, 1),
    (11112, 'FORGING_BENCH', 'SCORCHED_PLATE_QUENCH_150M', 3, 1),
    (11122, 'FORGING_BENCH', 'MINE_SWORD_BLANK_TEMPERING_150M', 3, 1),
    (11123, 'FORGING_BENCH', 'MINE_SWORD_TRIAL_REFORGE_120M', 3, 1),
    (11124, 'FORGING_BENCH', 'MINE_SWORD_DOSSIER_PROOFING_180M', 4, 1),
    (11125, 'FORGING_BENCH', 'MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M', 4, 1),
    (11126, 'FORGING_BENCH', 'MINE_SWORD_SIGIL_ANCHOR_240M', 4, 1),
    (11113, 'CAVE_DWELLING', 'ASH_HEARTH_STILLNESS_180M', 4, 1),
    (11114, 'FORGING_BENCH', 'ASH_BELL_TUNING_180M', 4, 1),
    (11115, 'CAVE_DWELLING', 'CORE_LIGHT_TEMPERING_240M', 5, 1),
    (11116, 'FORGING_BENCH', 'CORE_LIGHT_EDGE_TUNING_240M', 5, 1),
    (11117, 'FORGING_BENCH', 'CORE_PATTERN_TRACING_210M', 5, 1),
    (11118, 'FORGING_BENCH', 'CORE_PATTERN_WARDING_240M', 5, 1),
    (11119, 'FORGING_BENCH', 'CORE_PATTERN_CORRIDOR_TUNING_240M', 5, 1),
    (11120, 'FORGING_BENCH', 'CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M', 5, 1),
    (11121, 'FORGING_BENCH', 'CORE_PATTERN_SETTLED_CHARM_PATROL_360M', 5, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);

INSERT INTO world_tile (id, x, y, region_id, terrain_type, spirit_density, risk_level, special_location_type, special_location_code, resource_tags_json, encounter_tags_json)
VALUES
    (9301, 0, 0, 2001, 'town', 48, 1, 'TOWN', 'QINGYUN_MARKET', JSON_ARRAY('交易', '丹纹墨价', '行商线索'), JSON_ARRAY())
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    terrain_type = VALUES(terrain_type),
    spirit_density = VALUES(spirit_density),
    risk_level = VALUES(risk_level),
    special_location_type = VALUES(special_location_type),
    special_location_code = VALUES(special_location_code),
    resource_tags_json = VALUES(resource_tags_json),
    encounter_tags_json = VALUES(encounter_tags_json);

INSERT INTO map_node (id, code, region_id, anchor_tile_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, resource_tags_json, encounter_tags_json, unlock_rule_json, description, sort_order, enabled)
VALUES
    (15001, 'QINGYUN_MARKET', 2001, 9301, '青云坊', 'MARKET', '', '东荒', '青云平原', 1, 45, JSON_ARRAY('交易', '丹纹墨价', '行商线索'), JSON_ARRAY(), JSON_OBJECT('default', true), '东荒外围最稳定的散修坊市，适合买卖补给、核对丹纹墨价、打听地志和接触委托。', 10, 1),
    (15002, 'OUTER_SECT_HILL_NODE', 2001, NULL, '外门山坡', 'FIELD', '', '东荒', '青云平原', 1, 52, JSON_ARRAY('杂项材料'), JSON_ARRAY(), JSON_OBJECT('default', true), '新入道者常驻足的山坡，残留旧剑痕和基础修行线索。', 20, 1),
    (15003, 'SPIRIT_FIELD_NODE', 2002, NULL, '百草灵田', 'HERB_FIELD', '', '东荒', '青云平原', 2, 72, JSON_ARRAY('灵草', '木系材料'), JSON_ARRAY('灵田守卫'), JSON_OBJECT('default', true), '灵气温和的药田，凝露草、药性情报和宗门资源点都从这里展开。', 30, 1),
    (15004, 'MIST_FOREST_NODE', 2003, NULL, '迷雾林', 'FOREST', '', '东荒', '落日山脉', 4, 64, JSON_ARRAY('灵草', '妖兽材料'), JSON_ARRAY('山林妖兽'), JSON_OBJECT('default', true), '雾气遮蔽神识的林地，适合追踪、采药和验证探索补给。', 40, 1),
    (15005, 'ANCIENT_RUINS_NODE', 2005, NULL, '断碑遗迹', 'RUINS', '', '东荒', '落日山脉', 5, 58, JSON_ARRAY('遗迹残片'), JSON_ARRAY('遗迹剑影'), JSON_OBJECT('intelRequired', false), '残碑下仍有剑鸣回荡，事件链、秘境入口和战斗试炼会在这里交汇。', 50, 1),
    (15006, 'CAVE_ABODE_NODE', 2004, NULL, '临时洞府', 'CAVE', '', '东荒', '青云平原', 0, 60, JSON_ARRAY('洞府灵机'), JSON_ARRAY(), JSON_OBJECT('default', true), '可用于闭关、设施整备和派遣回收的临时洞府。', 60, 1),
    (15007, 'QINGXI_FERRY_NODE', 2006, NULL, '清溪渡口', 'FERRY', '', '东荒', '清溪水路', 3, 62, JSON_ARRAY('水灵贝', '水系材料', '行商线索'), JSON_ARRAY('水泽精怪'), JSON_OBJECT('default', true), '青云坊通往水泽的渡口，行情、护送和水系材料会在这里汇合。', 45, 1),
    (15008, 'BLACKSTONE_MINE_NODE', 2007, NULL, '黑石矿脉', 'MINE', '', '东荒', '落日山脉', 5, 74, JSON_ARRAY('黑铁矿', '炼器材料'), JSON_ARRAY('矿脉守卫'), JSON_OBJECT('default', true), '低阶炼器材料的主要产地，矿卫、塌方和宗门资源点围绕此处展开。', 55, 1),
    (15009, 'FLAME_WASTE_EDGE_NODE', 2008, NULL, '炎荒外缘', 'WASTELAND', '', '东荒', '落日山脉', 6, 66, JSON_ARRAY('炎骨片', '火系材料'), JSON_ARRAY('荒原凶兽', '精英敌人'), JSON_OBJECT('minRealm', 'FOUNDATION'), '筑基修士开始接触的灼热荒地，火骨、清剿和高风险探索在这里递进。', 65, 1),
    (15010, 'CORE_LIGHT_DAIS_NODE', 2005, NULL, '金丹照影台', 'RUINS', 'ANCIENT_RUINS_NODE', '东荒', '落日山脉', 8, 82, JSON_ARRAY('丹光碎片', '金丹材料', '遗迹剑意', '丹纹余痕'), JSON_ARRAY('丹光照影', '金影试压', '丹纹守影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE', 'realmStage', 'earlyCore'), '断碑遗迹深处的金丹照影台，金丹初成者可在此收拢丹光、试压灵威，并把丹光碎片带回炼丹与炼器。', 70, 1)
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

INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_tile_rule_json, entry_cost_json, step_count, drop_table_json, first_clear_reward_json, enabled)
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
    ), JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STREAM_CLOUD_BOOTS', 'quantity', 1), JSON_OBJECT('code', 'MYSTIC_ICE_CORE', 'quantity', 1))), 1),
    (9305, 'FLAME_BONE_CRYPT', '炎骨窟', 'FOUNDATION', JSON_OBJECT('terrain', 'wasteland'), JSON_OBJECT('spiritStone', 36), 4, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'TRAP', 'title', '踏入热砂', 'reward', JSON_OBJECT('exp', 70, 'spiritStone', 18)),
        JSON_OBJECT('step', 2, 'type', 'GATHER', 'title', '拾取温骨', 'reward', JSON_OBJECT('exp', 82, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '骨火回潮', 'reward', JSON_OBJECT('exp', 96, 'spiritStone', 26)),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '炎骨兽影', 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 2), JSON_OBJECT('code', 'LIGHTNING_MARROW', 'quantity', 1))))
    ), JSON_OBJECT('exp', 220, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1), JSON_OBJECT('code', 'PURE_JADE_MARROW', 'quantity', 1))), 1),
    (9306, 'ASH_REFINING_VAULT', '灰烬熔窟', 'FOUNDATION', JSON_OBJECT('specialLocation', 'SECRET_REALM', 'terrain', 'wasteland'), JSON_OBJECT('spiritStone', 42), 4, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '拾灰辨脉', 'reward', JSON_OBJECT('exp', 95, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1)))),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '避开熔岩余脉', 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 24)),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '灰火巡脉', 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1)))),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '熔窟炉心', 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1), JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))))
    ), JSON_OBJECT('exp', 280, 'items', JSON_ARRAY(JSON_OBJECT('code', 'EMBER_EDGE_RING', 'quantity', 1), JSON_OBJECT('code', 'CHARRED_BONE_ARMGUARD', 'quantity', 1), JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))), 1),
    (9307, 'CORE_LIGHT_DAIS', '金丹照影台', 'GOLDEN_CORE', JSON_OBJECT('specialLocation', 'RUINS', 'terrain', 'ruins'), JSON_OBJECT('spiritStone', 68), 4, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'EVENT', 'title', '照见丹影', 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 28)),
        JSON_OBJECT('step', 2, 'type', 'GATHER', 'title', '收拢丹光', 'reward', JSON_OBJECT('exp', 170, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'CREATION_SPIRIT_DEW', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '金影试压', 'reward', JSON_OBJECT('exp', 210, 'spiritStone', 42)),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '台心照神', 'reward', JSON_OBJECT('exp', 260, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'FIVE_ELEMENT_ORIGIN', 'quantity', 1))))
    ), JSON_OBJECT('exp', 360, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_CHARM', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'HEAVEN_MARROW_CRYSTAL', 'quantity', 1), JSON_OBJECT('code', 'CHAOS_SOURCE_CORE', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_realm = VALUES(min_realm),
    entrance_tile_rule_json = VALUES(entrance_tile_rule_json),
    entry_cost_json = VALUES(entry_cost_json),
    step_count = VALUES(step_count),
    drop_table_json = VALUES(drop_table_json),
    first_clear_reward_json = VALUES(first_clear_reward_json),
    enabled = VALUES(enabled);

-- Expanded continent map seed data, mirrors V154__expanded_continent_map.sql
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

INSERT INTO map_node (id, code, region_id, anchor_tile_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, resource_tags_json, encounter_tags_json, unlock_rule_json, description, sort_order, enabled)
VALUES
    (16001, 'TIDE_SOUND_PORT_NODE', 2101, NULL, '潮音外港', 'PORT', '', '沧澜海洲', '潮音群岛', 3, 66, JSON_ARRAY('潮汐贝', '水系材料', '海商线索'), JSON_ARRAY('海盗散修', '潮汐小妖'), JSON_OBJECT('minRealm', 'QI_REFINING'), '东荒出海后的第一处补给港，适合练气后期接触海洲商路。', 1100, 1),
    (16002, 'BLUE_REED_SHOAL_NODE', 2101, NULL, '青芦浅滩', 'MARSH', '', '沧澜海洲', '潮音群岛', 4, 70, JSON_ARRAY('青芦根', '水灵贝', '潮湿灵草'), JSON_ARRAY('滩涂蟹妖', '水蜥'), JSON_OBJECT('minRealm', 'QI_REFINING'), '潮音群岛边缘的浅滩，灵草产出稳定但涨潮会带来水妖。', 1110, 1),
    (16003, 'MOON_TIDE_COVE_NODE', 2101, NULL, '月潮湾', 'FERRY', '', '沧澜海洲', '潮音群岛', 4, 74, JSON_ARRAY('月潮贝', '潮汐水精', '航线情报'), JSON_ARRAY('夜潮妖鱼', '巡湾鲛卫'), JSON_OBJECT('minRealm', 'QI_REFINING'), '月夜涨潮时灵贝浮上海面，是群岛通往裂海的天然中转湾。', 1120, 1),
    (16004, 'SALT_MIST_MARKET_NODE', 2101, NULL, '盐雾小市', 'MARKET', '', '沧澜海洲', '潮音群岛', 3, 62, JSON_ARRAY('海盐灵晶', '低阶阵盘', '补给'), JSON_ARRAY('走私海修'), JSON_OBJECT('minRealm', 'QI_REFINING'), '雾气遮蔽的临时海市，低阶材料可在此换成航海补给。', 1130, 1),
    (16005, 'CORAL_RIFT_GATE_NODE', 2102, NULL, '珊瑚裂门', 'REEF', '', '沧澜海洲', '珊瑚裂海', 5, 78, JSON_ARRAY('珊瑚骨', '水火珊瑚', '裂海矿屑'), JSON_ARRAY('裂海鲨妖', '珊瑚守卫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '进入裂海的第一道珊瑚断门，筑基修士开始面对深水压制。', 1140, 1),
    (16006, 'DROWNED_BELL_REEF_NODE', 2102, NULL, '沉钟暗礁', 'RUINS', '', '沧澜海洲', '珊瑚裂海', 6, 82, JSON_ARRAY('沉钟铜片', '潮音残纹', '深海矿'), JSON_ARRAY('暗礁灵傀', '溺魂'), JSON_OBJECT('minRealm', 'FOUNDATION'), '海底古钟碎裂成礁，潮音残纹适合制符和阵法推演。', 1150, 1),
    (16007, 'DEEP_CURRENT_MINE_NODE', 2102, NULL, '深流矿眼', 'MINE', '', '沧澜海洲', '珊瑚裂海', 7, 86, JSON_ARRAY('深流玄铁', '海脉晶', '水系炼器材料'), JSON_ARRAY('矿眼海兽', '水压精怪'), JSON_OBJECT('minRealm', 'FOUNDATION'), '海流卷出玄铁矿眼，资源价值高但采掘风险同步上升。', 1160, 1),
    (16008, 'MERFOLK_OUTER_PORT_NODE', 2103, NULL, '鲛人外埠', 'PORT', '', '沧澜海洲', '鲛人商港', 5, 80, JSON_ARRAY('鲛绡', '潮汐契书', '商港情报'), JSON_ARRAY('鲛卫试探', '海商护卫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '鲛人商港的外层交易区，外来修士需用材料和信誉换取通行。', 1170, 1),
    (16009, 'PEARL_LEDGER_HALL_NODE', 2103, NULL, '珠账楼', 'MARKET', '', '沧澜海洲', '鲛人商港', 5, 76, JSON_ARRAY('灵珠账册', '鲛绡', '海贸订单'), JSON_ARRAY('账楼护卫', '契约海灵'), JSON_OBJECT('minRealm', 'FOUNDATION'), '商港定价与求购集中处，适合把海洲材料回流到坊市和副业。', 1180, 1),
    (16010, 'TIDE_KING_SHRINE_NODE', 2103, NULL, '潮王旧祠', 'RUINS', '', '沧澜海洲', '鲛人商港', 7, 88, JSON_ARRAY('潮王残玉', '海祭铭文', '水系金丹材料'), JSON_ARRAY('潮王残影', '深祠守灵'), JSON_OBJECT('minRealm', 'FOUNDATION'), '旧祠深处残留潮王法印，是海洲通往更高阶大洲的门槛。', 1190, 1),
    (16101, 'SNOWPINE_GATE_NODE', 2201, NULL, '雪松关', 'FIELD', '', '北溟雪原', '雪松边境', 5, 72, JSON_ARRAY('寒松脂', '雪线药草', '冰原路引'), JSON_ARRAY('雪狼妖', '寒鸦群'), JSON_OBJECT('minRealm', 'FOUNDATION'), '北溟雪原南侧关口，寒风会压低练气修士的行动能力。', 2100, 1),
    (16102, 'FROST_MOSS_VALLEY_NODE', 2201, NULL, '霜苔谷', 'FOREST', '', '北溟雪原', '雪松边境', 6, 76, JSON_ARRAY('霜苔', '寒脉草', '雪松木'), JSON_ARRAY('霜甲鹿妖', '雪线游魂'), JSON_OBJECT('minRealm', 'FOUNDATION'), '霜苔覆盖的低谷，冰木材料和药草形成稳定采集点。', 2110, 1),
    (16103, 'WHITE_BEAST_HUNTING_GROUND_NODE', 2201, NULL, '白兽猎场', 'BEAST_DEN', '', '北溟雪原', '雪松边境', 7, 74, JSON_ARRAY('白兽骨', '寒皮', '妖丹碎片'), JSON_ARRAY('白熊妖', '雪豹妖', '猎场首领'), JSON_OBJECT('minRealm', 'FOUNDATION'), '北溟外缘的妖兽猎场，适合筑基修士打磨持久战能力。', 2120, 1),
    (16104, 'BLACK_ICE_FERRY_NODE', 2202, NULL, '玄冰渡', 'FERRY', '', '北溟雪原', '玄冰湖', 7, 82, JSON_ARRAY('玄冰片', '寒湖水精', '渡湖情报'), JSON_ARRAY('冰湖水魅', '寒舟守卫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '玄冰湖上的固定渡点，湖面裂隙决定后续路线风险。', 2130, 1),
    (16105, 'MIRROR_ICE_LAKE_NODE', 2202, NULL, '镜冰湖心', 'ICE_FIELD', '', '北溟雪原', '玄冰湖', 8, 88, JSON_ARRAY('镜冰晶', '冰魄露', '寒阵纹'), JSON_ARRAY('镜影妖', '冰魄灵'), JSON_OBJECT('minRealm', 'FOUNDATION'), '湖心冰面映照心神，资源品质提升的同时容易触发幻影战斗。', 2140, 1),
    (16106, 'GLACIER_CRACK_MINE_NODE', 2202, NULL, '冰裂矿脊', 'MINE', '', '北溟雪原', '玄冰湖', 8, 92, JSON_ARRAY('冰裂玄晶', '寒铁', '冰系炼器材料'), JSON_ARRAY('冰脊守卫', '裂隙寒虫'), JSON_OBJECT('minRealm', 'FOUNDATION'), '冰脊下埋着寒铁矿脉，是北溟装备材料的主要来源。', 2150, 1),
    (16107, 'COLD_PALACE_OUTER_WALL_NODE', 2203, NULL, '寒宫外垣', 'RUINS', '', '北溟雪原', '北溟寒宫', 8, 96, JSON_ARRAY('寒宫瓦片', '冰阵残符', '金丹寒材'), JSON_ARRAY('寒宫残傀', '冰阵守影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '寒宫外层残墙仍保留冰阵压力，金丹修士才能稳定破阵。', 2160, 1),
    (16108, 'ICE_SOUL_STELE_NODE', 2203, NULL, '冰魄碑林', 'RUINS', '', '北溟雪原', '北溟寒宫', 9, 101, JSON_ARRAY('冰魄碑砂', '寒魂墨', '冰阵拓本'), JSON_ARRAY('碑林寒魂', '冰魄试炼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '碑林记录寒宫旧法，探索收益偏向制符、阵法和金丹神识。', 2170, 1),
    (16109, 'AURORA_COLD_POOL_NODE', 2203, NULL, '极光寒潭', 'CAVE', '', '北溟雪原', '北溟寒宫', 9, 108, JSON_ARRAY('极光寒水', '寒潭珠', '凝神材料'), JSON_ARRAY('寒潭蛟影', '极光灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '极光照入寒潭后凝成稀有水材，适合金丹后期温养神识。', 2180, 1),
    (16110, 'BEIMING_COLD_MARKET_NODE', 2203, NULL, '北溟寒市', 'MARKET', '', '北溟雪原', '北溟寒宫', 7, 94, JSON_ARRAY('寒市订单', '冰系材料', '高阶补给'), JSON_ARRAY('寒市护法'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '寒宫外形成的高阶小市，冰系资源可在此回流交易。', 2190, 1),
    (16111, 'FROST_STAR_PASS_NODE', 2203, NULL, '霜星关', 'FERRY', '', '北溟雪原', '北溟寒宫', 9, 104, JSON_ARRAY('霜星令', '极北星砂', '跨洲路引'), JSON_ARRAY('霜星守卫', '寒空妖禽'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '北溟通向雷火云陆与星陨航线的高空关隘。', 2200, 1),
    (16201, 'RED_SKY_ASH_PORT_NODE', 2301, NULL, '赤霄灰港', 'PORT', '', '雷火云陆', '赤霄火山', 7, 84, JSON_ARRAY('火山灰晶', '赤焰砂', '火路线索'), JSON_ARRAY('灰翼火鸦', '火脉散修'), JSON_OBJECT('minRealm', 'FOUNDATION'), '雷火云陆南缘的落脚港，灰晶和赤焰砂支撑筑基炼器线。', 3100, 1),
    (16202, 'LAVA_BONE_FIELD_NODE', 2301, NULL, '熔骨原', 'WASTELAND', '', '雷火云陆', '赤霄火山', 8, 88, JSON_ARRAY('熔骨', '火骨片', '赤脉药灰'), JSON_ARRAY('熔骨兽', '火毒虫群'), JSON_OBJECT('minRealm', 'FOUNDATION'), '火山骨原会持续消耗护体灵力，收益偏向火系材料。', 3110, 1),
    (16203, 'EARTHFIRE_FORGE_NODE', 2301, NULL, '地火炉窟', 'VOLCANO', '', '雷火云陆', '赤霄火山', 8, 94, JSON_ARRAY('地火精', '炉心灰晶', '炼器火种'), JSON_ARRAY('炉窟火灵', '熔岩傀儡'), JSON_OBJECT('minRealm', 'FOUNDATION'), '天然地火汇入炉窟，是筑基到金丹过渡装备的重要材料点。', 3120, 1),
    (16204, 'SCARLET_FLAME_RIDGE_NODE', 2301, NULL, '绛焰岭', 'VOLCANO', '', '雷火云陆', '赤霄火山', 9, 98, JSON_ARRAY('绛焰晶', '火脉鳞', '赤霄矿'), JSON_ARRAY('绛焰蜥王', '火岭精英'), JSON_OBJECT('minRealm', 'FOUNDATION'), '火脉最活跃的山岭，精英敌人与稀有矿材同时出现。', 3130, 1),
    (16205, 'THUNDER_EDGE_STEPPE_NODE', 2302, NULL, '雷缘草原', 'THUNDER', '', '雷火云陆', '雷鸣高原', 8, 96, JSON_ARRAY('雷击草', '云铁屑', '雷纹皮'), JSON_ARRAY('雷角犀', '电纹狼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '雷鸣高原边缘草原，金丹修士开始适应持续雷压。', 3140, 1),
    (16206, 'CLOUD_IRON_MINE_NODE', 2302, NULL, '云铁矿台', 'MINE', '', '雷火云陆', '雷鸣高原', 9, 102, JSON_ARRAY('云铁', '雷砂', '高阶炼器材料'), JSON_ARRAY('矿台雷傀', '云铁守兽'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '浮空矿台吸附雷砂，适合打造雷火类金丹装备。', 3150, 1),
    (16207, 'THUNDER_TRIAL_ALTAR_NODE', 2302, NULL, '雷劫试坛', 'THUNDER', '', '雷火云陆', '雷鸣高原', 10, 108, JSON_ARRAY('劫雷残纹', '雷心石', '试炼令'), JSON_ARRAY('劫雷化身', '雷坛守影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '高原中心的试炼坛，风险高但能产出雷法与突破相关线索。', 3160, 1),
    (16208, 'CLOUD_FORGE_OUTER_MARKET_NODE', 2303, NULL, '云炉外市', 'MARKET', '', '雷火云陆', '云炉天市', 7, 94, JSON_ARRAY('云炉订单', '雷火补给', '炼器图样'), JSON_ARRAY('商会护卫'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '云炉天市外层，材料交易、装备委托和跨洲航线在此汇合。', 3170, 1),
    (16209, 'SKY_ANVIL_TERRACE_NODE', 2303, NULL, '天砧台', 'SKY_CITY', '', '雷火云陆', '云炉天市', 9, 106, JSON_ARRAY('天砧碎铁', '云炉火印', '雷火金丹材料'), JSON_ARRAY('天砧炉灵', '云匠试炼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '高空锻台承接雷火，适合金丹修士推进高阶装备线。', 3180, 1),
    (16210, 'STORMLIGHT_GATE_NODE', 2303, NULL, '风雷天门', 'FERRY', '', '雷火云陆', '云炉天市', 10, 112, JSON_ARRAY('风雷令', '天门星砂', '跨洲航标'), JSON_ARRAY('风雷守门人', '天门雷禽'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '通往星陨海的风雷门户，只有稳定金丹灵压才能通过。', 3190, 1),
    (16301, 'STAR_SAND_OUTPOST_NODE', 2401, NULL, '星砂前哨', 'PORT', '', '星陨海', '星砂外环', 8, 104, JSON_ARRAY('星砂', '虚光藻', '星海路引'), JSON_ARRAY('星砂盗修', '虚光小妖'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '星陨海外环前哨，金丹修士在此校准星海航线。', 4100, 1),
    (16302, 'MOON_TIDE_REEF_NODE', 2401, NULL, '月汐礁', 'REEF', '', '星陨海', '星砂外环', 8, 108, JSON_ARRAY('月潮贝', '星潮珊瑚', '月华水精'), JSON_ARRAY('月汐妖鱼', '星礁灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '星月潮汐交汇的礁群，水系与星系材料少量重叠。', 4110, 1),
    (16303, 'SILVER_SAND_BELT_NODE', 2401, NULL, '银砂带', 'STAR_SEA', '', '星陨海', '星砂外环', 9, 112, JSON_ARRAY('银星砂', '星核尘', '虚空药引'), JSON_ARRAY('银砂游灵', '星潮妖'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '外环主资源带，星砂品质稳定但会吸引虚光妖物。', 4120, 1),
    (16304, 'STAR_WHALE_GRAVE_NODE', 2401, NULL, '星鲸骨湾', 'BEAST_DEN', '', '星陨海', '星砂外环', 9, 116, JSON_ARRAY('星鲸骨', '鲸油灵脂', '星海兽材'), JSON_ARRAY('星鲸残魂', '骨湾兽群'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '古星鲸尸骨形成的湾区，是高阶兽材与魂材交错点。', 4130, 1),
    (16305, 'FALLEN_MAST_RUINS_NODE', 2402, NULL, '坠桅遗址', 'RUINS', '', '星陨海', '坠星古航路', 9, 118, JSON_ARRAY('星舟木', '古航图残页', '星盘碎片'), JSON_ARRAY('古舟傀儡', '航路残影'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '坠毁星舟的外层遗址，可追溯古航线和星盘材料。', 4140, 1),
    (16306, 'VOID_COMPASS_PLATFORM_NODE', 2402, NULL, '虚罗盘台', 'RUINS', '', '星陨海', '坠星古航路', 10, 122, JSON_ARRAY('虚罗盘碎片', '空间纹', '高阶阵材'), JSON_ARRAY('罗盘守影', '虚空裂灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '古航路的定位台仍在转动，空间材料和虚空敌人都会在此出现。', 4150, 1),
    (16307, 'METEOR_CORE_MINE_NODE', 2402, NULL, '陨核矿坑', 'MINE', '', '星陨海', '坠星古航路', 10, 128, JSON_ARRAY('陨核碎片', '星铁', '金丹后期炼器材料'), JSON_ARRAY('陨核守兽', '星铁傀儡'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '坠星核心砸出的矿坑，产出质量高且战斗强度稳定上升。', 4160, 1),
    (16308, 'ANCIENT_STAR_DOCK_NODE', 2402, NULL, '古星坞', 'PORT', '', '星陨海', '坠星古航路', 10, 124, JSON_ARRAY('星坞订单', '古舟零件', '跨界补给'), JSON_ARRAY('星坞护卫', '失控舟灵'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '古代星舟停靠坞，修复航标后才能触达天幕星门。', 4170, 1),
    (16309, 'SKY_VEIL_GATE_MARKET_NODE', 2403, NULL, '天幕关市', 'MARKET', '', '星陨海', '天幕星门', 9, 120, JSON_ARRAY('星门路引', '虚空补给', '高阶订单'), JSON_ARRAY('关市巡修'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '星门外层关市，元婴航线、星门令和幽冥渡资在此定价。', 4180, 1),
    (16310, 'BROKEN_STAR_GATE_NODE', 2403, NULL, '破星门', 'VOID_RIFT', '', '星陨海', '天幕星门', 11, 134, JSON_ARRAY('星门碎晶', '虚空裂片', '元婴空间材料'), JSON_ARRAY('星门裂影', '虚空兽'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '破损星门仍能短暂打开虚空裂隙，非元婴修士难以承受。', 4190, 1),
    (16311, 'VOID_TIDE_OBSERVATORY_NODE', 2403, NULL, '虚潮观星台', 'SKY_CITY', '', '星陨海', '天幕星门', 11, 138, JSON_ARRAY('虚潮星图', '观星玉', '空间阵图'), JSON_ARRAY('观星残魂', '虚潮灵'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '观星台记录虚潮涨落，是进入幽冥边境前的关键情报点。', 4200, 1),
    (16312, 'NETHER_STAR_BEACON_NODE', 2403, NULL, '冥星航标', 'FERRY', '', '星陨海', '天幕星门', 12, 140, JSON_ARRAY('冥星灯芯', '跨界航标', '魂灯材料'), JSON_ARRAY('冥星守影', '虚空渡灵'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '星门深处的幽冥航标，指向鬼雾渡口。', 4210, 1),
    (16401, 'GHOST_MIST_OUTER_FERRY_NODE', 2501, NULL, '鬼雾外渡', 'FERRY', '', '幽冥边境', '鬼雾渡口', 10, 118, JSON_ARRAY('魂灯芯', '鬼雾露', '阴路文书'), JSON_ARRAY('鬼雾船夫', '阴风小鬼'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '幽冥边境外侧渡点，金丹修士可短暂停留但难以深入。', 5100, 1),
    (16402, 'SOUL_LAMP_WHARF_NODE', 2501, NULL, '魂灯栈桥', 'PORT', '', '幽冥边境', '鬼雾渡口', 10, 122, JSON_ARRAY('魂灯油', '阴木板', '渡口契书'), JSON_ARRAY('魂灯守卫', '无面渡客'), JSON_OBJECT('minRealm', 'GOLDEN_CORE'), '魂灯照亮的栈桥，渡资、阴材和幽冥委托在此汇合。', 5110, 1),
    (16403, 'ASH_REED_MARSH_NODE', 2501, NULL, '灰芦沼', 'MARSH', '', '幽冥边境', '鬼雾渡口', 11, 126, JSON_ARRAY('灰芦根', '阴湿药草', '魂泥'), JSON_ARRAY('沼泽阴灵', '灰芦鬼虫'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '鬼雾内侧的灰芦沼，资源带有强烈阴性反噬。', 5120, 1),
    (16404, 'NETHER_RIVER_SHOAL_NODE', 2502, NULL, '冥河浅濑', 'ABYSS', '', '幽冥边境', '冥河骨原', 11, 132, JSON_ARRAY('冥河砂', '魂晶碎片', '阴水精'), JSON_ARRAY('冥河鱼妖', '浅濑幽魂'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '冥河冲刷出的浅濑，是元婴修士开始稳定收集魂晶的地点。', 5130, 1),
    (16405, 'WHITE_BONE_PLAIN_NODE', 2502, NULL, '白骨平原', 'BEAST_DEN', '', '幽冥边境', '冥河骨原', 12, 136, JSON_ARRAY('白骨玉', '冥兽骨', '魂火残渣'), JSON_ARRAY('白骨冥兽', '骨原巡影'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '骨原上冥兽频繁出没，战斗收益高且失败代价大。', 5140, 1),
    (16406, 'SOUL_CRYSTAL_MINE_NODE', 2502, NULL, '魂晶矿窟', 'MINE', '', '幽冥边境', '冥河骨原', 12, 142, JSON_ARRAY('魂晶', '黑骨矿', '元婴炼器材料'), JSON_ARRAY('魂晶矿灵', '黑骨傀儡'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '冥河下层矿窟，魂晶是元婴装备和阵法的重要材料。', 5150, 1),
    (16407, 'YELLOW_SPRING_GATE_NODE', 2503, NULL, '黄泉城门', 'NECROPOLIS', '', '幽冥边境', '黄泉旧都', 13, 146, JSON_ARRAY('旧都砖', '命灯灰', '阴司令牌'), JSON_ARRAY('黄泉门卒', '旧都阴兵'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '旧都城门仍有阴兵巡逻，是进入核心区的第一道试炼。', 5160, 1),
    (16408, 'FORGOTTEN_MARKET_NODE', 2503, NULL, '忘川旧市', 'MARKET', '', '幽冥边境', '黄泉旧都', 12, 138, JSON_ARRAY('忘川契书', '阴司订单', '高阶魂材'), JSON_ARRAY('旧市牙人', '契约鬼商'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '旧都残存的阴市，魂材交易与高阶委托同时出现。', 5170, 1),
    (16409, 'UNDERWORLD_ARCHIVE_NODE', 2503, NULL, '阴司藏卷楼', 'RUINS', '', '幽冥边境', '黄泉旧都', 13, 150, JSON_ARRAY('阴司遗卷', '判词残页', '魂契墨'), JSON_ARRAY('藏卷书灵', '判官残影'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '藏卷楼保存旧都法度残页，偏向神识、阵法和剧情线索。', 5180, 1),
    (16410, 'KING_OF_GHOSTS_TERRACE_NODE', 2503, NULL, '万魂王庭', 'ABYSS', '', '幽冥边境', '黄泉旧都', 14, 158, JSON_ARRAY('万魂玉', '王庭残印', '元婴突破线索'), JSON_ARRAY('万魂王影', '旧都精英'), JSON_OBJECT('minRealm', 'NASCHANT_SOUL'), '旧都最深处的王庭残台，是当前地图最高风险与最高收益节点。', 5190, 1)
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
