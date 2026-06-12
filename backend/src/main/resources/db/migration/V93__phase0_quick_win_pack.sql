-- Phase0 gameplay quick win pack: typed sky phenomena, trial tower, auxiliary material cap,
-- and delve default density tuning.

CREATE TABLE IF NOT EXISTS sky_phenomenon_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    effect_json JSON NOT NULL,
    weight INT NOT NULL DEFAULT 100,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sky_template_enabled (enabled, weight)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_sky_phenomenon (
    id BIGINT PRIMARY KEY,
    phenomenon_code VARCHAR(64) NOT NULL,
    active_date DATE NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_date_code (active_date, phenomenon_code),
    INDEX idx_world_sky_date (active_date),
    CONSTRAINT fk_world_sky_template FOREIGN KEY (phenomenon_code) REFERENCES sky_phenomenon_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tower_modifier_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    effect_json JSON NOT NULL,
    weight INT NOT NULL DEFAULT 100,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_tower_modifier_enabled (enabled, weight)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tower_week (
    id BIGINT PRIMARY KEY,
    week_key VARCHAR(16) NOT NULL UNIQUE,
    seed BIGINT NOT NULL,
    modifier_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_tower_progress (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    week_key VARCHAR(16) NOT NULL,
    highest_floor INT NOT NULL DEFAULT 0,
    previous_highest_floor INT NOT NULL DEFAULT 0,
    sweep_used TINYINT NOT NULL DEFAULT 0,
    weekly_reward_claimed TINYINT NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_week (player_id, week_key),
    INDEX idx_tower_week_rank (week_key, highest_floor, updated_at),
    CONSTRAINT fk_player_tower_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_weekly_material_counter (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    week_key VARCHAR(16) NOT NULL,
    counter_type VARCHAR(32) NOT NULL DEFAULT 'AUX_MATERIAL',
    count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_week_type (player_id, week_key, counter_type),
    CONSTRAINT fk_weekly_material_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_delve_milestone (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    node_id BIGINT NOT NULL,
    milestone_type VARCHAR(32) NOT NULL,
    claimed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_node_milestone (player_id, node_id, milestone_type),
    CONSTRAINT fk_delve_milestone_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_delve_milestone_node FOREIGN KEY (node_id) REFERENCES map_node(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('material.weekly_auxiliary_cap', '20', '每名玩家每周可获得的灵纹辅料上限', 1),
    ('material.auxiliary_overcap_spirit_stone', '25', '每份超出周上限的灵纹辅料折算灵石', 1),
    ('sky.daily_count', '2', '每日全服生效的天象灵潮数量', 1),
    ('sky.effect_percent_cap', '15', '天象百分比效果绝对值上限', 1),
    ('tower.hp_growth_percent', '15', '试炼塔敌方气血每层成长百分比', 1),
    ('tower.attack_growth_percent', '10', '试炼塔敌方攻击每层成长百分比', 1),
    ('tower.defense_growth_percent', '8', '试炼塔敌方防御每层成长百分比', 1),
    ('world.delve.complex_event_chance', '50', '探幽每层触发带选项复杂事件的百分比概率', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO sky_phenomenon_template (id, code, name, description, effect_json, weight, enabled)
VALUES
    (930001, 'FIRE_TIDE', '火灵潮', '火行灵机上涌，火法与炼丹炉火更易成势。', JSON_ARRAY(JSON_OBJECT('type','BATTLE_ELEMENT_DAMAGE','element','FIRE','percent',10), JSON_OBJECT('type','CRAFT_OUTPUT_BONUS','professionCode','ALCHEMY','extraCount',1)), 100, 1),
    (930002, 'EARTH_VEIN_QUAKE', '地脉震动', '矿脉和地气翻涌，矿类材料更易显露。', JSON_ARRAY(JSON_OBJECT('type','DROP_RATE','itemTag','ORE','percent',15)), 100, 1),
    (930003, 'HEART_DEMON_WHISPER', '心魔低语', '心魔低语扰动神识，探幽更危险也更容易撞见奇遇。', JSON_ARRAY(JSON_OBJECT('type','DELVE_RISK','percent',10), JSON_OBJECT('type','DELVE_COMPLEX_EVENT','percent',15)), 100, 1),
    (930004, 'SPIRIT_MARKET_BOOM', '灵市繁荣', '坊市人气鼎盛，交易抽成暂降。', JSON_ARRAY(JSON_OBJECT('type','MARKET_FEE','percent',-15)), 100, 1),
    (930005, 'GOLDEN_WIND', '金风肃杀', '金风肃杀，金系功法锋芒更盛。', JSON_ARRAY(JSON_OBJECT('type','BATTLE_ELEMENT_DAMAGE','element','METAL','percent',10)), 100, 1),
    (930006, 'WOOD_GROWTH', '木气滋长', '木气滋长，草药与灵植更易丰收。', JSON_ARRAY(JSON_OBJECT('type','DROP_RATE','itemTag','HERB','percent',15)), 100, 1),
    (930007, 'WATER_MOON_CLARITY', '水月澄明', '水月澄明，水系术法与炼丹调和更稳。', JSON_ARRAY(JSON_OBJECT('type','BATTLE_ELEMENT_DAMAGE','element','WATER','percent',10), JSON_OBJECT('type','CRAFT_OUTPUT_BONUS','professionCode','ALCHEMY','extraCount',1)), 100, 1),
    (930008, 'THICK_EARTH', '土脉厚载', '土脉厚载，土系护持更得地气。', JSON_ARRAY(JSON_OBJECT('type','BATTLE_ELEMENT_DAMAGE','element','EARTH','percent',10)), 100, 1),
    (930009, 'THUNDER_NIGHT', '雷霆夜', '雷声入夜，雷系术法更易破势。', JSON_ARRAY(JSON_OBJECT('type','BATTLE_ELEMENT_DAMAGE','element','THUNDER','percent',12)), 100, 1),
    (930010, 'SPIRIT_FOG', '灵雾蔽日', '灵雾遮蔽灵识，探幽风险暂降但收获略淡。', JSON_ARRAY(JSON_OBJECT('type','DELVE_RISK','percent',-10), JSON_OBJECT('type','DROP_RATE','itemTag','ALL','percent',-5)), 100, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    effect_json = VALUES(effect_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO tower_modifier_template (id, code, name, description, effect_json, weight, enabled)
VALUES
    (931001, 'MIND_FLAME', '心火上涌', '敌方攻击提高，速战速决更重要。', JSON_OBJECT('enemyAttackPercent', 10), 100, 1),
    (931002, 'BONE_PRESSURE', '骨压如山', '敌方气血提高，考验持续输出。', JSON_OBJECT('enemyHpPercent', 12), 100, 1),
    (931003, 'SILENT_FIELD', '寂息场', '敌方防御提高，低攻击构筑更难推进。', JSON_OBJECT('enemyDefensePercent', 8), 100, 1),
    (931004, 'CLEAR_MIND', '澄念', '玩家控制与护持更稳定。', JSON_OBJECT('playerControlAlwaysHit', true), 80, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    effect_json = VALUES(effect_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled)
VALUES
    (930101, 'GOLD_PATTERN_STONE', '金纹石', 'MATERIAL', 'RARE', 'QI_REFINING', '带有金行细纹的辅料，可用于本命法宝锻造。来源：试炼塔周结算、探幽里程碑。', 1),
    (930102, 'WOOD_PATTERN_SAND', '木纹砂', 'MATERIAL', 'RARE', 'QI_REFINING', '带有木行生机的辅料，可用于本命法宝锻造。来源：试炼塔周结算、探幽里程碑。', 1),
    (930103, 'WATER_PATTERN_PEARL', '水纹珠', 'MATERIAL', 'RARE', 'QI_REFINING', '凝有水行纹路的辅料，可用于本命法宝锻造。来源：试炼塔周结算、探幽里程碑。', 1),
    (930104, 'FIRE_PATTERN_CRYSTAL', '火纹晶', 'MATERIAL', 'RARE', 'QI_REFINING', '映着火行纹路的辅料，可用于本命法宝锻造。来源：试炼塔周结算、探幽里程碑。', 1),
    (930105, 'EARTH_PATTERN_JADE', '土纹璞', 'MATERIAL', 'RARE', 'QI_REFINING', '沉稳厚重的土行辅料，可用于本命法宝锻造。来源：试炼塔周结算、探幽里程碑。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    description = VALUES(description),
    enabled = VALUES(enabled);
