-- 四期 B：灵宠系统。
-- 探索中降服妖兽，携带 1 只参与单人 PVE 战斗（复用一期多单位引擎的我方第 2 单位），喂养升级，可随派遣。
-- 红线：灵宠战力为本体 30%~40%；周本 3 真人满编不可携宠；首版不进入切磋/排位等 PVP。

-- ===== 1. 模板与玩家灵宠 =====

CREATE TABLE IF NOT EXISTS pet_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    element VARCHAR(16) NOT NULL,              -- METAL/WOOD/WATER/FIRE/EARTH/THUNDER
    rarity VARCHAR(16) NOT NULL,               -- COMMON/RARE/EPIC
    stat_percent_json JSON NOT NULL,           -- {"hp":35,"attack":38,"defense":30}
    skill_pool_json JSON NOT NULL,             -- [skillCode...]
    capture_source_json JSON NOT NULL,         -- [DELVE_DEEP, SECRET_REALM_BOSS, RAID_SMALL_BOSS]
    description VARCHAR(255) NOT NULL DEFAULT '',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_pet_template_enabled (enabled, rarity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_pet (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    pet_code VARCHAR(64) NOT NULL,
    nickname VARCHAR(32) NULL,
    level INT NOT NULL DEFAULT 1,
    exp BIGINT NOT NULL DEFAULT 0,
    skill_json JSON NOT NULL,                  -- 实际习得技能 [skillCode...]
    active TINYINT NOT NULL DEFAULT 0,         -- 出战中（每人至多 1 只）
    captured_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_pet_player (player_id),
    CONSTRAINT fk_player_pet_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 2. 灵宠模板（首批 10 种，复用现有技能 code 作技能池） =====
-- stat_percent 基线 30%~35%（满级随成长趋近 40%）。技能池取现有同元素攻击/辅助技。

INSERT INTO pet_template (id, code, name, element, rarity, stat_percent_json, skill_pool_json, capture_source_json, description, enabled)
VALUES
    (1010001, 'PET_STONE_BEAST', '石甲兽', 'EARTH', 'COMMON',
        JSON_OBJECT('hp', 35, 'attack', 30, 'defense', 38),
        JSON_ARRAY('EARTH_GUARD', 'EARTH_GUARD'), JSON_ARRAY('DELVE_DEEP'),
        '矿洞中以矿石为食的甲兽，皮坚甲厚，护主有方。', 1),
    (1010002, 'PET_SPIRIT_FOX', '灵狐', 'WOOD', 'RARE',
        JSON_OBJECT('hp', 32, 'attack', 38, 'defense', 28),
        JSON_ARRAY('QI_WOOD_THORN', 'WOOD_HEALING'), JSON_ARRAY('DELVE_DEEP', 'SECRET_REALM_BOSS'),
        '林间通灵的狐妖，灵巧迅捷，能治愈亦能搏杀。', 1),
    (1010003, 'PET_WATER_DRAGONLING', '蛟雏', 'WATER', 'EPIC',
        JSON_OBJECT('hp', 36, 'attack', 36, 'defense', 32),
        JSON_ARRAY('WATER_SHIELD', 'WATER_SHIELD'), JSON_ARRAY('SECRET_REALM_BOSS', 'RAID_SMALL_BOSS'),
        '水泽中尚未化龙的蛟雏，潜力深厚，攻守兼备。', 1),
    (1010004, 'PET_FLAME_BIRD', '火羽雀', 'FIRE', 'RARE',
        JSON_OBJECT('hp', 30, 'attack', 40, 'defense', 26),
        JSON_ARRAY('QI_FIRE_SPARK', 'QI_FIRE_SPARK'), JSON_ARRAY('DELVE_DEEP', 'SECRET_REALM_BOSS'),
        '栖于火脉的赤羽灵雀，烈性如火，爆发凌厉。', 1),
    (1010005, 'PET_METAL_WOLF', '金睛狼', 'METAL', 'COMMON',
        JSON_OBJECT('hp', 33, 'attack', 36, 'defense', 30),
        JSON_ARRAY('QI_METAL_EDGE', 'QI_METAL_WARD'), JSON_ARRAY('DELVE_DEEP'),
        '荒野金睛狼，獠牙利如金刃，群猎成性。', 1),
    (1010006, 'PET_THUNDER_APE', '雷纹猿', 'THUNDER', 'EPIC',
        JSON_OBJECT('hp', 34, 'attack', 40, 'defense', 30),
        JSON_ARRAY('QI_METAL_EDGE'), JSON_ARRAY('RAID_SMALL_BOSS'),
        '周身缠绕雷纹的灵猿，力大势沉，一击如雷。', 1),
    (1010007, 'PET_WOOD_SERPENT', '青鳞蟒', 'WOOD', 'COMMON',
        JSON_OBJECT('hp', 38, 'attack', 30, 'defense', 32),
        JSON_ARRAY('QI_WOOD_THORN'), JSON_ARRAY('DELVE_DEEP'),
        '深林青鳞巨蟒，缠勒之力惊人，血厚耐战。', 1),
    (1010008, 'PET_EARTH_TURTLE', '玄甲龟', 'EARTH', 'RARE',
        JSON_OBJECT('hp', 40, 'attack', 26, 'defense', 40),
        JSON_ARRAY('EARTH_GUARD', 'EARTH_GUARD'), JSON_ARRAY('SECRET_REALM_BOSS'),
        '负甲玄龟，守御无双，是护持型灵宠的上选。', 1),
    (1010009, 'PET_FIRE_LIZARD', '炎鳞蜥', 'FIRE', 'COMMON',
        JSON_OBJECT('hp', 31, 'attack', 37, 'defense', 28),
        JSON_ARRAY('QI_FIRE_SPARK'), JSON_ARRAY('DELVE_DEEP'),
        '火山岩缝间的炎鳞蜥，喷吐烈焰，性烈好斗。', 1),
    (1010010, 'PET_WATER_SPIRIT', '水灵儿', 'WATER', 'RARE',
        JSON_OBJECT('hp', 34, 'attack', 32, 'defense', 34),
        JSON_ARRAY('QI_WATER_MEND', 'WATER_SHIELD'), JSON_ARRAY('DELVE_DEEP', 'SECRET_REALM_BOSS'),
        '灵泉所化的水灵，温润护主，长于回护。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name), element = VALUES(element), rarity = VALUES(rarity),
    stat_percent_json = VALUES(stat_percent_json), skill_pool_json = VALUES(skill_pool_json),
    capture_source_json = VALUES(capture_source_json), description = VALUES(description), enabled = VALUES(enabled);

-- ===== 3. 道具：缚灵索（降服概率×2）、易兽丹（重 roll 技能） =====

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled)
VALUES
    (1010101, 'PET_CAPTURE_ROPE', '缚灵索', 'MATERIAL', 'RARE', 'QI_REFINING',
        '炼器副业以黑铁矿与灵草炼成的缚灵法器，降服妖兽时使用可令成功率翻倍。', 1),
    (1010102, 'PET_SKILL_PILL', '易兽丹', 'PILL', 'RARE', 'QI_REFINING',
        '炼丹副业秘制丹药，喂予灵宠可重新激发其潜能，重置所习得的技能。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name), item_type = VALUES(item_type), rarity = VALUES(rarity),
    realm_required = VALUES(realm_required), description = VALUES(description), enabled = VALUES(enabled);

-- ===== 4. game_config =====

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('pet.capture_daily_limit', '5', '每日降服尝试次数上限', 1),
    ('pet.capture_base_percent_common', '15', '普通妖兽基础降服概率', 1),
    ('pet.capture_base_percent_rare', '8', '稀有妖兽基础降服概率', 1),
    ('pet.capture_base_percent_epic', '3', '史诗妖兽基础降服概率', 1),
    ('pet.capture_rope_multiplier', '2', '使用缚灵索的降服概率倍率', 1),
    ('pet.stat_growth_percent_per_level', '0.6', '灵宠每级面板成长百分比（相对占比）', 1),
    ('pet.longtask_bonus_percent_common', '5', '普通灵宠随派遣奖励加成百分比', 1),
    ('pet.longtask_bonus_percent_rare', '8', '稀有灵宠随派遣奖励加成百分比', 1),
    ('pet.longtask_bonus_percent_epic', '10', '史诗灵宠随派遣奖励加成百分比', 1),
    ('pet.max_per_player', '8', '兽栏灵宠数量上限', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
