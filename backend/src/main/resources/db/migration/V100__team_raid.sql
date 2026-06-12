-- 三期：组队周本与 roll 点分配。
-- 3 人固定队的周常大型副本：72 小时窗口，多阶段（小 Boss×3 → 机关层 → 终 Boss），
-- 职责构成（主攻/破势/护持），失败叠加凶性，终 Boss 跨尝试持久化血量，
-- 固定产出本命主材 + roll 点稀有掉落。前置：一期多单位战斗引擎、二期本命法宝（主材消费方）。

-- ===== 1. 队伍 =====

CREATE TABLE IF NOT EXISTS raid_team (
    id BIGINT PRIMARY KEY,
    name VARCHAR(32) NOT NULL,
    leader_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    disbanded_at DATETIME NULL,
    INDEX idx_raid_team_leader (leader_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS raid_team_member (
    id BIGINT PRIMARY KEY,
    team_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    role VARCHAR(16) NOT NULL,                 -- MAIN/BREAK/GUARD
    is_puppet TINYINT NOT NULL DEFAULT 0,      -- 1=借用离线快照补位
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_raid_member_team_player (team_id, player_id),
    UNIQUE KEY uk_raid_member_team_role (team_id, role),
    INDEX idx_raid_member_player (player_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 2. 周本模板与阶段 =====

CREATE TABLE IF NOT EXISTS raid_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    min_realm VARCHAR(32) NOT NULL,
    boss_element VARCHAR(16) NOT NULL,
    description VARCHAR(255) NOT NULL DEFAULT '',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_raid_template_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS raid_stage_template (
    id BIGINT PRIMARY KEY,
    raid_code VARCHAR(64) NOT NULL,
    stage_index INT NOT NULL,                  -- 1..5
    stage_type VARCHAR(24) NOT NULL,           -- SMALL_BOSS / MECHANISM / FINAL_BOSS
    name VARCHAR(64) NOT NULL,
    npc_group_json JSON NULL,                  -- [{templateId, statPercent}]
    mechanism_json JSON NULL,                  -- {items:[{code, quantity}]}
    boss_hp INT NOT NULL DEFAULT 0,            -- 战斗阶段 Boss/主敌总血量（0=用模板默认）
    enabled TINYINT NOT NULL DEFAULT 1,
    UNIQUE KEY uk_raid_stage (raid_code, stage_index)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS raid_loot_pool (
    id BIGINT PRIMARY KEY,
    raid_code VARCHAR(64) NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    weight INT NOT NULL DEFAULT 100,
    enabled TINYINT NOT NULL DEFAULT 1,
    INDEX idx_raid_loot_pool_raid (raid_code, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 3. 运行实例 =====

CREATE TABLE IF NOT EXISTS raid_run (
    id BIGINT PRIMARY KEY,
    team_id BIGINT NOT NULL,
    raid_code VARCHAR(64) NOT NULL,
    week_key VARCHAR(16) NOT NULL,
    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at DATETIME NOT NULL,
    scheduled_window_start DATETIME NULL,
    stage_state_json JSON NOT NULL,            -- {stages:{idx:{cleared,lastHitPlayerId,bossHpRemaining,ferocity}}, perfect, mechanism:{...}}
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',  -- ACTIVE/CLEARED/FAILED
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_raid_run_team_week (team_id, week_key),
    INDEX idx_raid_run_status (status, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS raid_run_attempt (
    id BIGINT PRIMARY KEY,
    run_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    week_key VARCHAR(16) NOT NULL,
    stage_index INT NOT NULL,
    battle_room_id VARCHAR(64) NULL,
    result VARCHAR(16) NOT NULL,               -- WIN/LOSE
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_raid_attempt_run (run_id),
    INDEX idx_raid_attempt_player_week (player_id, week_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS raid_loot_roll (
    id BIGINT PRIMARY KEY,
    run_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    deadline DATETIME NOT NULL,
    assigned_player_id BIGINT NULL,
    settled TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_raid_loot_run (run_id, settled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS raid_loot_roll_entry (
    id BIGINT PRIMARY KEY,
    roll_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    roll_value INT NULL,                       -- 1~100, NULL=未表态
    passed TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_raid_roll_player (roll_id, player_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 4. 首发周本配置：荒古兽王窟（练气后期~筑基） =====

INSERT INTO raid_template (id, code, name, min_realm, boss_element, description, enabled)
VALUES
    (1000001, 'ANCIENT_BEAST_DEN', '荒古兽王窟', 'QI_REFINING', 'EARTH',
        '荒古凶兽盘踞的古窟，三头小兽王镇守，深处兽骨大阵后是荒古兽王。3 人协力方能讨平。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name), min_realm = VALUES(min_realm), boss_element = VALUES(boss_element),
    description = VALUES(description), enabled = VALUES(enabled);

-- 复用现有 NPC 模板作为周本敌人（FOUNDATION 段），boss_hp 显式标定（跨尝试持久化以此为满血基准）。
-- 3001 ROGUE_CULTIVATOR / 3008 FLAME_BONE_BEAST / 3003 等 FOUNDATION 怪；终 Boss 用高血量标定。
INSERT INTO raid_stage_template (id, raid_code, stage_index, stage_type, name, npc_group_json, mechanism_json, boss_hp, enabled)
VALUES
    (1000101, 'ANCIENT_BEAST_DEN', 1, 'SMALL_BOSS', '石鳞蛮兽',
        JSON_ARRAY(JSON_OBJECT('templateId', 3008, 'statPercent', 130)), NULL, 900, 1),
    (1000102, 'ANCIENT_BEAST_DEN', 2, 'SMALL_BOSS', '穴居蛛母',
        JSON_ARRAY(JSON_OBJECT('templateId', 3003, 'statPercent', 130)), NULL, 900, 1),
    (1000103, 'ANCIENT_BEAST_DEN', 3, 'SMALL_BOSS', '嗜血狼王',
        JSON_ARRAY(JSON_OBJECT('templateId', 3008, 'statPercent', 140)), NULL, 950, 1),
    (1000104, 'ANCIENT_BEAST_DEN', 4, 'MECHANISM', '兽骨大阵',
        NULL, JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'GOLD_PATTERN_STONE', 'quantity', 6), JSON_OBJECT('code', 'EARTH_PATTERN_JADE', 'quantity', 6))), 0, 1),
    (1000105, 'ANCIENT_BEAST_DEN', 5, 'FINAL_BOSS', '荒古兽王',
        JSON_ARRAY(JSON_OBJECT('templateId', 3008, 'statPercent', 170)), NULL, 3200, 1)
ON DUPLICATE KEY UPDATE
    stage_type = VALUES(stage_type), name = VALUES(name), npc_group_json = VALUES(npc_group_json),
    mechanism_json = VALUES(mechanism_json), boss_hp = VALUES(boss_hp), enabled = VALUES(enabled);

-- roll 池：稀有辅料礼包（用现有灵纹辅料代表高阶礼包）。
INSERT INTO raid_loot_pool (id, raid_code, item_template_id, quantity, weight, enabled)
SELECT 1000201, 'ANCIENT_BEAST_DEN', id, 5, 100, 1 FROM item_template WHERE code = 'FIRE_PATTERN_CRYSTAL' LIMIT 1;
INSERT INTO raid_loot_pool (id, raid_code, item_template_id, quantity, weight, enabled)
SELECT 1000202, 'ANCIENT_BEAST_DEN', id, 5, 100, 1 FROM item_template WHERE code = 'WATER_PATTERN_PEARL' LIMIT 1;

-- ===== 5. game_config =====

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('raid.window_hours', '72', '组队周本副本窗口时长（小时）', 1),
    ('raid.member_weekly_attempts', '3', '每名成员每周战斗阶段出战次数上限', 1),
    ('raid.ferocity_per_fail_percent', '8', '战斗阶段失败一次叠加的 Boss 凶性攻击百分比', 1),
    ('raid.ferocity_cap_percent', '40', '凶性攻击加成上限百分比', 1),
    ('raid.fail_carryover_percent', '30', '到期未通关终 Boss 已损血量按此比例折算为下周减血', 1),
    ('raid.role_main_damage_percent', '20', '主攻职责造成伤害加成百分比', 1),
    ('raid.role_break_bonus_percent', '100', '破势职责对护盾/机关额外伤害百分比', 1),
    ('raid.role_break_penalty_percent', '30', '破势职责普通伤害削减百分比', 1),
    ('raid.role_guard_reduction_percent', '25', '护持职责自身伤害削减百分比', 1),
    ('raid.mechanism_break_discount_percent', '30', '队内有破势职责时机关层需求量折扣百分比', 1),
    ('raid.loot_roll_hours', '48', 'roll 点表态时限（小时）', 1),
    ('raid.base_main_material', '6', '通关每人固定本命主材产出', 1),
    ('raid.perfect_bonus_material', '2', '全程零失败追加主材', 1),
    ('raid.fail_week_material', '2', '到期未通关安慰性主材产出', 1),
    ('raid.puppet_max_per_team', '1', '每队最多傀儡补位数', 1),
    ('raid.leave_cooldown_hours', '24', '退队冷却小时数', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);

-- 三期上线：法宝胚来源由世界 Boss 切换为周本首通保底。
UPDATE game_config SET config_value = 'RAID' WHERE config_key = 'natal.embryo_source';
