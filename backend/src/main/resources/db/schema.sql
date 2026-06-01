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
    (15009, 'FLAME_WASTE_EDGE_NODE', 2008, NULL, '炎荒外缘', 'WASTELAND', '', '东荒', '落日山脉', 6, 66, JSON_ARRAY('炎骨片', '火系材料'), JSON_ARRAY('荒原凶兽', '精英敌人'), JSON_OBJECT('minRealm', 'FOUNDATION'), '筑基修士开始接触的灼热荒地，火骨、清剿和高风险探索在这里递进。', 65, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_id = VALUES(region_id),
    node_type = VALUES(node_type),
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
    (15124, 15009, 15008, 'FLYING', 60, 9, 'FOUNDATION', JSON_OBJECT('minRealm', 'FOUNDATION'), 1)
ON DUPLICATE KEY UPDATE
    route_type = VALUES(route_type),
    travel_seconds = VALUES(travel_seconds),
    spirit_stone_cost = VALUES(spirit_stone_cost),
    min_realm = VALUES(min_realm),
    unlock_rule_json = VALUES(unlock_rule_json),
    enabled = VALUES(enabled);
