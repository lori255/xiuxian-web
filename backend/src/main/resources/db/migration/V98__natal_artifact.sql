-- 二期：本命法宝与概率锻造。
-- 为五条修行路线各提供一件专属本命法宝：独立本命槽、概率锻造升阶（全游戏首个启用失败概率的养成线）、
-- 高阶解锁路线专属本命技能。本命法宝为全规划的总进度线与最大灵石回收器，目标成型周期 8~12 周。
--
-- 灵纹辅料（GOLD/WOOD/WATER/FIRE/EARTH _PATTERN_*）已在 V93 快赢包建档，本迁移仅新增：
--   主材（玄铁法骨）、法宝胚（NATAL_EMBRYO）、转纹配方所需物品建档、5 法宝模板、阶规则、5 本命技能。

-- ===== 1. 数据表 =====

CREATE TABLE IF NOT EXISTS natal_artifact_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    path_code VARCHAR(32) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL,
    per_stage_bonus_json JSON NOT NULL,
    milestone_percent_json JSON NOT NULL,
    stage_skill_json JSON NOT NULL,
    preferred_aux_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_natal_template_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_natal_artifact (
    player_id BIGINT PRIMARY KEY,
    artifact_code VARCHAR(64) NOT NULL,
    stage INT NOT NULL DEFAULT 0,
    fail_streak INT NOT NULL DEFAULT 0,
    dormant TINYINT NOT NULL DEFAULT 0,
    forged_at DATETIME NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_player_natal_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS natal_forge_stage_rule (
    stage INT PRIMARY KEY,
    success_percent INT NOT NULL,
    main_material_count INT NOT NULL,
    aux_material_count INT NOT NULL,
    spirit_stone_cost INT NOT NULL,
    fail_refund_half TINYINT NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS natal_forge_log (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    target_stage INT NOT NULL,
    success TINYINT NOT NULL,
    pity_triggered TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_natal_forge_log_player (player_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 2. 物品建档：主材、法宝胚、转纹副产 =====

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled)
VALUES
    (980001, 'NATAL_EMBRYO', '本命法宝胚', 'MATERIAL', 'LEGENDARY', 'QI_REFINING',
        '蕴含先天灵机的法宝胚，可由修行路线 6 级以上者认主，凝成与本命相契的法宝。来源：世界 Boss 主力档首次达成（三期周本上线后转为周本首通保底）。', 1),
    (980002, 'NATAL_FORGE_BONE', '玄铁法骨', 'MATERIAL', 'EPIC', 'QI_REFINING',
        '锻造本命法宝的主材，质坚而含灵，每淬一阶皆需若干。来源：组队周本（三期上线前临时挂世界 Boss 高贡献档）。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    description = VALUES(description),
    enabled = VALUES(enabled);

-- ===== 3. 法宝模板（5 条，与路线一一对应） =====
-- 偏好灵纹取该路线主修元素对应的灵纹石（V93 已建档：GOLD/WOOD/WATER/FIRE/EARTH _PATTERN_*）。

INSERT INTO natal_artifact_template
    (id, code, name, path_code, description, per_stage_bonus_json, milestone_percent_json, stage_skill_json, preferred_aux_json, enabled)
VALUES
    (980101, 'NATAL_SWORD', '本命剑·青锋', 'SWORD',
        '剑修本命，随主人剑意同淬，锋芒日盛。',
        JSON_OBJECT('attack', 4, 'hp', 6),
        JSON_OBJECT('4', 2, '7', 3, '10', 5),
        JSON_ARRAY(JSON_OBJECT('stage', 7, 'skillCode', 'NATAL_SWORD_SKILL'), JSON_OBJECT('stage', 10, 'skillLevelTo', 3)),
        JSON_ARRAY('GOLD_PATTERN_STONE', 'FIRE_PATTERN_CRYSTAL'), 1),
    (980102, 'NATAL_RELIC', '金身舍利', 'BODY',
        '体修本命，舍利凝于丹田，护体如金身不坏。',
        JSON_OBJECT('hp', 14, 'defense', 2),
        JSON_OBJECT('4', 2, '7', 3, '10', 5),
        JSON_ARRAY(JSON_OBJECT('stage', 7, 'skillCode', 'NATAL_RELIC_SKILL'), JSON_OBJECT('stage', 10, 'skillLevelTo', 3)),
        JSON_ARRAY('EARTH_PATTERN_JADE', 'GOLD_PATTERN_STONE'), 1),
    (980103, 'NATAL_FURNACE', '本命丹炉·九转', 'ALCHEMY',
        '丹修本命，炉火九转，温养气血灵力。',
        JSON_OBJECT('mp', 8, 'hp', 8),
        JSON_OBJECT('4', 2, '7', 3, '10', 5),
        JSON_ARRAY(JSON_OBJECT('stage', 7, 'skillCode', 'NATAL_FURNACE_SKILL'), JSON_OBJECT('stage', 10, 'skillLevelTo', 3)),
        JSON_ARRAY('FIRE_PATTERN_CRYSTAL', 'WATER_PATTERN_PEARL'), 1),
    (980104, 'NATAL_SEAL', '本命法印·五行', 'SPELL',
        '法修本命，法印调和五行，术法更盛。',
        JSON_OBJECT('mp', 10, 'attack', 3),
        JSON_OBJECT('4', 2, '7', 3, '10', 5),
        JSON_ARRAY(JSON_OBJECT('stage', 7, 'skillCode', 'NATAL_SEAL_SKILL'), JSON_OBJECT('stage', 10, 'skillLevelTo', 3)),
        JSON_ARRAY('WATER_PATTERN_PEARL', 'WOOD_PATTERN_SAND'), 1),
    (980105, 'NATAL_DISK', '本命阵盘·周天', 'ARTIFACT',
        '器修本命，阵盘周天运转，攻守兼备。',
        JSON_OBJECT('defense', 4, 'attack', 2, 'mp', 4),
        JSON_OBJECT('4', 2, '7', 3, '10', 5),
        JSON_ARRAY(JSON_OBJECT('stage', 7, 'skillCode', 'NATAL_DISK_SKILL'), JSON_OBJECT('stage', 10, 'skillLevelTo', 3)),
        JSON_ARRAY('GOLD_PATTERN_STONE', 'EARTH_PATTERN_JADE'), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    per_stage_bonus_json = VALUES(per_stage_bonus_json),
    milestone_percent_json = VALUES(milestone_percent_json),
    stage_skill_json = VALUES(stage_skill_json),
    preferred_aux_json = VALUES(preferred_aux_json),
    enabled = VALUES(enabled);

-- ===== 4. 锻造阶规则（1~10 阶，定稿数值） =====

INSERT INTO natal_forge_stage_rule (stage, success_percent, main_material_count, aux_material_count, spirit_stone_cost, fail_refund_half)
VALUES
    (1, 100, 1, 2, 200, 0),
    (2, 100, 2, 3, 400, 0),
    (3, 100, 3, 5, 600, 0),
    (4, 80, 4, 6, 1000, 0),
    (5, 70, 5, 8, 1400, 0),
    (6, 60, 6, 9, 1800, 0),
    (7, 50, 7, 11, 2400, 1),
    (8, 40, 8, 12, 3000, 1),
    (9, 30, 9, 14, 3600, 1),
    (10, 20, 12, 18, 5000, 1)
ON DUPLICATE KEY UPDATE
    success_percent = VALUES(success_percent),
    main_material_count = VALUES(main_material_count),
    aux_material_count = VALUES(aux_material_count),
    spirit_stone_cost = VALUES(spirit_stone_cost),
    fail_refund_half = VALUES(fail_refund_half);

-- ===== 5. 本命技能（5 条主动技，source=NATAL，不可学习/遗忘，占独立本命技能位） =====
-- 倍率按现有同境界技能 1.2~1.4 倍设定。realm_required=QI_REFINING 以便低境界即生效（7 阶法宝需路线 21 级，本身已是门槛）。

INSERT INTO skill (id, code, name, type, path_type, element, damage, mp_cost, cooldown, realm_required, learn_exp, learn_spirit_stone, upgrade_exp_base, upgrade_spirit_stone_base, enabled, description)
VALUES
    (980201, 'NATAL_SWORD_SKILL', '本命剑诀·裂空', 'ATTACK', 'NATAL', 'METAL', 60, 14, 2, 'QI_REFINING', 0, 0, 0, 0, 1, '本命剑全力一击，高倍率单体伤害并短暂提升自身攻击。'),
    (980202, 'NATAL_RELIC_SKILL', '金身震慑', 'DEFENSE', 'NATAL', 'EARTH', 0, 14, 3, 'QI_REFINING', 0, 0, 0, 0, 1, '金身舍利绽放，凝护身护盾并削弱当前之敌攻击。'),
    (980203, 'NATAL_FURNACE_SKILL', '丹火护心', 'SUPPORT', 'NATAL', 'FIRE', 0, 16, 3, 'QI_REFINING', 0, 0, 0, 0, 1, '丹炉真火护心，大额治疗并附持续回复。'),
    (980204, 'NATAL_SEAL_SKILL', '五行轮转', 'ATTACK', 'NATAL', 'WATER', 44, 14, 2, 'QI_REFINING', 0, 0, 0, 0, 1, '法印催动五行轮转，中倍率伤害并附元素削弱。'),
    (980205, 'NATAL_DISK_SKILL', '阵盘困缚', 'ATTACK', 'NATAL', 'EARTH', 40, 15, 3, 'QI_REFINING', 0, 0, 0, 0, 1, '周天阵盘困敌，造成伤害并有概率定身。')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    path_type = VALUES(path_type),
    element = VALUES(element),
    damage = VALUES(damage),
    mp_cost = VALUES(mp_cost),
    cooldown = VALUES(cooldown),
    enabled = VALUES(enabled),
    description = VALUES(description);

-- 本命技能结构化效果（复用 skill_effect 引擎）。
-- 治疗/护盾类 target 暂置 SELF（一期多单位引擎上线后改为 SINGLE_ALLY）。
INSERT INTO skill_effect (id, skill_id, scope, trigger_timing, target, effect_type, stat_key, base_value, value_per_level, percent_value, percent_per_level, duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled)
VALUES
    -- 剑修：高倍率单体 + 自身攻击短暂提升（用 STAT_REDUCE 削弱敌方攻击表达「锋芒压制」的近似，改用自身增益须新 handler，这里以伤害为主 + 敌防御削弱）
    (980301, 980201, 'ACTIVE', 'ON_CAST', 'ENEMY', 'DAMAGE', NULL, 60, 8, 0, 0, 0, 0, 100, 1, 100, '裂空斩，高倍率单体伤害', 1),
    (980302, 980201, 'ACTIVE', 'ON_CAST', 'ENEMY', 'STAT_REDUCE', 'DEFENSE', 8, 2, 0, 0, 2, 0, 100, 1, 110, '剑气裂甲，削弱敌防御', 1),
    -- 体修：护盾 + 削弱敌攻击
    (980303, 980202, 'ACTIVE', 'ON_CAST', 'SELF', 'SHIELD', NULL, 60, 10, 0, 0, 3, 0, 100, 1, 100, '金身护盾', 1),
    (980304, 980202, 'ACTIVE', 'ON_CAST', 'ENEMY', 'STAT_REDUCE', 'ATTACK', 12, 3, 0, 0, 2, 0, 100, 1, 110, '震慑削攻', 1),
    -- 丹修：大额治疗 + HOT
    (980305, 980203, 'ACTIVE', 'ON_CAST', 'SELF', 'HEAL', NULL, 70, 12, 0, 0, 0, 0, 100, 1, 100, '丹火护心治疗', 1),
    (980306, 980203, 'ACTIVE', 'ON_CAST', 'SELF', 'HOT', 'HEAL', 18, 4, 0, 0, 3, 0, 100, 1, 110, '真火温养，持续回复', 1),
    -- 法修：中倍率伤害 + 敌灵力削弱
    (980307, 980204, 'ACTIVE', 'ON_CAST', 'ENEMY', 'DAMAGE', NULL, 44, 6, 0, 0, 0, 0, 100, 1, 100, '五行轮转伤害', 1),
    (980308, 980204, 'ACTIVE', 'ON_CAST', 'ENEMY', 'STAT_REDUCE', 'ATTACK', 8, 2, 0, 0, 2, 0, 100, 1, 110, '五行克伐，削弱敌攻', 1),
    -- 器修：伤害 + 定身概率
    (980309, 980205, 'ACTIVE', 'ON_CAST', 'ENEMY', 'DAMAGE', NULL, 40, 5, 0, 0, 0, 0, 100, 1, 100, '阵盘困缚伤害', 1),
    (980310, 980205, 'ACTIVE', 'ON_CAST', 'ENEMY', 'CONTROL', 'ROOT', 0, 0, 0, 0, 1, 0, 55, 1, 110, '周天困缚，概率定身', 1)
ON DUPLICATE KEY UPDATE
    base_value = VALUES(base_value),
    value_per_level = VALUES(value_per_level),
    duration_rounds = VALUES(duration_rounds),
    chance_percent = VALUES(chance_percent),
    description = VALUES(description),
    enabled = VALUES(enabled);

-- ===== 6. game_config =====

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('natal.unlock_path_level', '6', '本命法宝认主所需的修行路线等级', 1),
    ('natal.stage_per_path_level', '3', '本命法宝阶数上限 = 路线等级 ÷ 该值（向下取整）', 1),
    ('natal.pity_threshold', '2', '连续失败达到该次数后下次锻造必成', 1),
    ('natal.embryo_source', 'WORLD_BOSS', '法宝胚来源：WORLD_BOSS（三期前）/RAID（三期后周本）', 1),
    ('natal.reforge_stone_cost', '5000', '重铸本源消耗灵石', 1),
    ('natal.reforge_main_material', '10', '重铸本源消耗主材数量', 1),
    ('natal.reforge_keep_percent', '70', '重铸本源后保留的阶数百分比', 1),
    ('natal.embryo_world_boss_min_tier', 'MAIN_FORCE', '世界 Boss 临时来源下，达到该贡献档及以上首次赠送法宝胚', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);

-- ===== 7. 成就与称号 =====
-- 「全服首位 10 阶」唯一性成就奖励限定称号「器成天命」。
-- 注：现有 title attr_json 仅支持 hp/mp/attack/defense 固定值（PlayerService.parseTitleEffect），
-- 故此称号以一档显著固定值表达「天命加身」，不走百分比（百分比通道仅灵根/本命里程碑使用）。
INSERT INTO title_template (id, code, name, rarity, attr_json, enabled)
SELECT 980401, 'NATAL_GRAND_MASTER', '器成天命', 'LEGENDARY', JSON_OBJECT('hp', 30, 'mp', 20, 'attack', 6, 'defense', 5), 1
WHERE NOT EXISTS (SELECT 1 FROM title_template WHERE code = 'NATAL_GRAND_MASTER');
