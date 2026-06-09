-- V56 技能效果表 + 100+ 功法扩展。
-- passive_effect_json 仅在本迁移内作为旧数据搬迁输入，迁移完成后删除；运行时唯一效果来源为 skill_effect。

CREATE TABLE skill_effect (
    id BIGINT PRIMARY KEY COMMENT '主键',
    skill_id BIGINT NOT NULL COMMENT '技能 ID',
    scope VARCHAR(16) NOT NULL COMMENT 'ACTIVE/PASSIVE',
    trigger_timing VARCHAR(32) NOT NULL COMMENT 'ON_CAST/ON_HIT/ON_EQUIP/ROUND_END 等',
    target VARCHAR(16) NOT NULL DEFAULT 'ENEMY' COMMENT 'SELF/ENEMY',
    effect_type VARCHAR(32) NOT NULL COMMENT 'DAMAGE/HEAL/SHIELD/CONTROL/DOT/HOT/STAT_BONUS 等',
    stat_key VARCHAR(32) NULL COMMENT 'HP/MP/ATTACK/DEFENSE/CULTIVATION_RATE/BREAKTHROUGH_RATE/EXPLORE_RISK/STUN 等',
    base_value INT NOT NULL DEFAULT 0 COMMENT '基础数值',
    value_per_level INT NOT NULL DEFAULT 0 COMMENT '每级追加数值',
    percent_value INT NOT NULL DEFAULT 0 COMMENT '基础百分比修正',
    percent_per_level INT NOT NULL DEFAULT 0 COMMENT '每级百分比修正',
    duration_rounds INT NOT NULL DEFAULT 0 COMMENT '持续回合',
    duration_per_level INT NOT NULL DEFAULT 0 COMMENT '每级追加持续回合',
    chance_percent INT NOT NULL DEFAULT 100 COMMENT '触发概率',
    max_stacks INT NOT NULL DEFAULT 1 COMMENT '最大层数',
    priority INT NOT NULL DEFAULT 100 COMMENT '执行顺序',
    description VARCHAR(255) NOT NULL DEFAULT '' COMMENT '效果说明',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_skill_effect_skill FOREIGN KEY (skill_id) REFERENCES skill(id) ON DELETE CASCADE,
    INDEX idx_skill_effect_skill (skill_id),
    INDEX idx_skill_effect_scope (scope, trigger_timing),
    INDEX idx_skill_effect_type (effect_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='技能结构化效果表';

-- 历史迁移中境界模板写作 NASCENT_SOUL，但战斗、地图、装备与前端均使用 NASCHANT_SOUL。
UPDATE realm_template
SET code = 'NASCHANT_SOUL'
WHERE code = 'NASCENT_SOUL';

INSERT INTO skill (
    id, code, name, type, path_type, element, damage, mp_cost, cooldown, realm_required,
    learn_exp, learn_spirit_stone, upgrade_exp_base, upgrade_spirit_stone_base,
    passive_effect_json, enabled, description
)
VALUES
    (11001, 'QI_METAL_EDGE', '凝金剑诀', 'ATTACK', 'COMBAT', 'METAL', 36, 9, 1, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '凝金成刃，出手快，适合练气期稳定压低敌方气血。'),
    (11002, 'QI_METAL_WARD', '金鳞护气', 'DEFENSE', 'DEFENSE', 'METAL', 0, 11, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '以细碎金鳞护住经脉，短时抵挡低阶攻势。'),
    (11003, 'QI_METAL_BONE', '金骨入门诀', 'PASSIVE', 'BODY', 'METAL', 0, 0, 0, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT('attack', 1, 'defense', 1), 1, '以金气淬骨，装配后提升攻击与防御。'),
    (11004, 'QI_WOOD_THORN', '青藤刺', 'ATTACK', 'COMBAT', 'WOOD', 34, 8, 1, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '借草木灵机凝成藤刺，低耗且稳定。'),
    (11005, 'QI_WOOD_RENEW', '小青回息', 'SUPPORT', 'HEAL', 'WOOD', -26, 12, 3, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '引一缕青木生机回流，恢复气血。'),
    (11006, 'QI_WOOD_BREATH', '草木吐纳篇', 'PASSIVE', 'TUNA', 'WOOD', 0, 0, 0, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT('cultivationRatePercent', 3, 'mp', 4), 1, '调和草木生机，提升闭关收益与灵力。'),
    (11007, 'QI_WATER_NEEDLE', '清水针', 'ATTACK', 'COMBAT', 'WATER', 35, 9, 1, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '将水灵压成细针，适合低阶水泽战斗。'),
    (11008, 'QI_WATER_MEND', '润脉术', 'SUPPORT', 'HEAL', 'WATER', -30, 14, 3, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '以水气润脉，恢复略高但消耗也更高。'),
    (11009, 'QI_WATER_MIND', '静水守心诀', 'PASSIVE', 'MIND', 'WATER', 0, 0, 0, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT('mp', 6, 'defense', 1), 1, '心如静水，装配后提升灵力与防御。'),
    (11010, 'QI_FIRE_SPARK', '赤焰弹', 'ATTACK', 'COMBAT', 'FIRE', 48, 17, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '凝出赤焰弹，伤害较高但消耗偏高。'),
    (11011, 'QI_FIRE_SMOKE', '烟火迷身', 'CONTROL', 'COMBAT', 'FIRE', 40, 15, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '烟火扰乱身形，兼具伤害与短暂控制。'),
    (11012, 'QI_FIRE_HEART', '火心诀', 'PASSIVE', 'COMBAT', 'FIRE', 0, 0, 0, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT('attack', 1, 'mp', 4), 1, '温养火心，装配后提升攻击与灵力。'),
    (11013, 'QI_EARTH_STRIKE', '坠石击', 'ATTACK', 'COMBAT', 'EARTH', 42, 13, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '引土石下坠，消耗适中。'),
    (11014, 'QI_EARTH_WALL', '土墙护身', 'DEFENSE', 'DEFENSE', 'EARTH', 0, 10, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '立土墙护住身前，低耗防御。'),
    (11015, 'QI_EARTH_BODY', '厚土锻体篇', 'PASSIVE', 'BODY', 'EARTH', 0, 0, 0, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT('hp', 10, 'defense', 1), 1, '厚土入体，装配后提升气血与防御。'),
    (11016, 'QI_THUNDER_PALM', '引雷掌', 'ATTACK', 'COMBAT', 'THUNDER', 54, 22, 3, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '勉强引雷入掌，爆发高但冷却长。'),
    (11017, 'QI_THUNDER_FLASH', '惊雷定步', 'CONTROL', 'COMBAT', 'THUNDER', 44, 18, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '雷音震步，造成伤害并短暂眩晕。'),
    (11018, 'QI_THUNDER_NERVE', '雷息淬脉诀', 'PASSIVE', 'MIND', 'THUNDER', 0, 0, 0, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT('attack', 1, 'mp', 5), 1, '雷息淬脉，装配后提升攻击与灵力。'),
    (11019, 'QI_WIND_BLADE', '轻风刃', 'ATTACK', 'COMBAT', 'WIND', 44, 15, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '轻风成刃，出手灵动。'),
    (11020, 'QI_WIND_SNARE', '回风缚影', 'CONTROL', 'COMBAT', 'WIND', 36, 12, 1, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '回风牵制身形，低消耗短控。'),
    (11021, 'QI_WIND_STEP', '风行小周天', 'PASSIVE', 'TUNA', 'WIND', 0, 0, 0, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT('attack', 1, 'cultivationRatePercent', 2), 1, '风息行周天，提升攻击与修炼效率。'),
    (11022, 'QI_ICE_SPIKE', '霜刺', 'ATTACK', 'COMBAT', 'ICE', 40, 14, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '凝霜成刺，稳定破开护体灵光。'),
    (11023, 'QI_ICE_SKIN', '薄霜护体', 'DEFENSE', 'DEFENSE', 'ICE', 0, 12, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '薄霜覆体，短暂抵御伤害。'),
    (11024, 'QI_ICE_MIND', '冰心初篇', 'PASSIVE', 'MIND', 'ICE', 0, 0, 0, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT('mp', 5, 'defense', 1), 1, '冰心守念，提升灵力与防御。'),
    (11025, 'QI_MIXED_RIPPLE', '混元波', 'ATTACK', 'COMBAT', 'MIXED', 46, 18, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '混合五行灵气形成波纹冲击。'),
    (11026, 'QI_MIXED_SETTLE', '调元术', 'SUPPORT', 'HEAL', 'MIXED', -24, 10, 2, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT(), 1, '调和杂气，低耗恢复。'),
    (11027, 'QI_MIXED_CYCLE', '小混元周天', 'PASSIVE', 'TUNA', 'MIXED', 0, 0, 0, 'QI_REFINING', 0, 0, 0, 0, JSON_OBJECT('hp', 6, 'mp', 6, 'cultivationRatePercent', 2), 1, '小混元周天兼顾气血、灵力与修炼效率。'),
    (11028, 'FD_METAL_RAIN', '剑雨诀', 'ATTACK', 'COMBAT', 'METAL', 70, 24, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '筑基剑气分化成雨，稳定压制敌手。'),
    (11029, 'FD_METAL_BARRIER', '金甲成罡', 'DEFENSE', 'DEFENSE', 'METAL', 0, 24, 3, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '以金甲成罡，抵挡筑基攻势。'),
    (11030, 'FD_METAL_BODY', '剑骨筑基篇', 'PASSIVE', 'BODY', 'METAL', 0, 0, 0, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT('attack', 2, 'defense', 2), 1, '筑剑骨入道基，提升攻击与防御。'),
    (11031, 'FD_WOOD_SPEAR', '木灵枪', 'ATTACK', 'COMBAT', 'WOOD', 66, 22, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '木灵凝枪，消耗较低。'),
    (11032, 'FD_WOOD_REGEN', '续脉青华术', 'SUPPORT', 'HEAL', 'WOOD', -54, 28, 3, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '青华续脉，恢复气血。'),
    (11033, 'FD_WOOD_ROOT', '青华根息诀', 'PASSIVE', 'TUNA', 'WOOD', 0, 0, 0, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT('cultivationRatePercent', 4, 'mp', 10), 1, '根息扎入道基，提升闭关效率与灵力。'),
    (11034, 'FD_WATER_STREAM', '分流剑', 'ATTACK', 'COMBAT', 'WATER', 68, 23, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '分水成剑，灵动稳定。'),
    (11035, 'FD_WATER_REVIVE', '活水回元', 'SUPPORT', 'HEAL', 'WATER', -60, 30, 3, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '活水回元，治疗量较高。'),
    (11036, 'FD_WATER_SOUL', '水府凝神篇', 'PASSIVE', 'MIND', 'WATER', 0, 0, 0, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT('mp', 12, 'defense', 2), 1, '水府凝神，提升灵力与防御。'),
    (11037, 'FD_FIRE_BLADE', '玄火刃', 'ATTACK', 'COMBAT', 'FIRE', 86, 34, 3, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '玄火凝刃，筑基期高爆发。'),
    (11038, 'FD_FIRE_BLIND', '烈烟遮目', 'CONTROL', 'COMBAT', 'FIRE', 72, 30, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '烈烟遮蔽视线，兼具伤害和控制。'),
    (11039, 'FD_FIRE_CORE', '炎基诀', 'PASSIVE', 'COMBAT', 'FIRE', 0, 0, 0, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT('attack', 2, 'mp', 8), 1, '以炎气稳固道基，提升攻击与灵力。'),
    (11040, 'FD_EARTH_HAMMER', '碎岩锤', 'ATTACK', 'COMBAT', 'EARTH', 76, 27, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '土行灵力凝锤，伤害稳健。'),
    (11041, 'FD_EARTH_BASTION', '岩垒护身', 'DEFENSE', 'DEFENSE', 'EARTH', 0, 25, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '岩垒护住周身，低冷却防御。'),
    (11042, 'FD_EARTH_MERIDIAN', '山脉锻体篇', 'PASSIVE', 'BODY', 'EARTH', 0, 0, 0, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT('hp', 18, 'defense', 2), 1, '山脉之势入经脉，提升气血与防御。'),
    (11043, 'FD_THUNDER_ARC', '雷弧斩', 'ATTACK', 'COMBAT', 'THUNDER', 96, 42, 3, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '雷弧一闪，筑基高爆发。'),
    (11044, 'FD_THUNDER_STUN', '震雷锁影', 'CONTROL', 'COMBAT', 'THUNDER', 80, 36, 3, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '雷音锁住影子，造成伤害和眩晕。'),
    (11045, 'FD_THUNDER_PULSE', '雷基炼脉诀', 'PASSIVE', 'MIND', 'THUNDER', 0, 0, 0, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT('attack', 2, 'mp', 12), 1, '雷息炼脉，提升攻击与灵力。'),
    (11046, 'FD_WIND_CRESCENT', '罡风月刃', 'ATTACK', 'COMBAT', 'WIND', 82, 32, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '罡风化月刃，出手快。'),
    (11047, 'FD_WIND_BIND', '风绳缚影', 'CONTROL', 'COMBAT', 'WIND', 68, 26, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '风绳缚影，低耗控制。'),
    (11048, 'FD_WIND_BREATH', '风息筑基篇', 'PASSIVE', 'TUNA', 'WIND', 0, 0, 0, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT('attack', 2, 'cultivationRatePercent', 3), 1, '风息入基，提升攻击与修炼效率。'),
    (11049, 'FD_ICE_LANCE', '玄冰枪', 'ATTACK', 'COMBAT', 'ICE', 78, 30, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '玄冰凝枪，攻守均衡。'),
    (11050, 'FD_ICE_ARMOR', '玄冰甲', 'DEFENSE', 'DEFENSE', 'ICE', 0, 28, 3, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '玄冰覆甲，持续护身。'),
    (11051, 'FD_ICE_HEART', '冰魄守心篇', 'PASSIVE', 'MIND', 'ICE', 0, 0, 0, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT('mp', 12, 'defense', 2), 1, '冰魄守心，提升灵力与防御。'),
    (11052, 'FD_MIXED_WAVE', '两仪灵波', 'ATTACK', 'COMBAT', 'MIXED', 88, 38, 3, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '两仪灵气成波，综合爆发。'),
    (11053, 'FD_MIXED_HARMONY', '两仪调息', 'SUPPORT', 'HEAL', 'MIXED', -50, 26, 2, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT(), 1, '两仪调息，冷却较短。'),
    (11054, 'FD_MIXED_ROOT', '两仪根基诀', 'PASSIVE', 'TUNA', 'MIXED', 0, 0, 0, 'FOUNDATION', 0, 0, 0, 0, JSON_OBJECT('hp', 12, 'mp', 12, 'cultivationRatePercent', 3), 1, '两仪根基兼顾气血、灵力与修炼效率。'),
    (11055, 'GC_METAL_PRESS', '丹金剑压', 'ATTACK', 'COMBAT', 'METAL', 116, 46, 2, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '金丹灵压入剑，稳定压制。'),
    (11056, 'GC_METAL_DOME', '丹金罩', 'DEFENSE', 'DEFENSE', 'METAL', 0, 42, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '丹金成罩，抵挡金丹斗法。'),
    (11057, 'GC_METAL_SEAL', '金丹剑印', 'PASSIVE', 'COMBAT', 'METAL', 0, 0, 0, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT('attack', 3, 'defense', 3), 1, '剑印刻入金丹，提升攻击与防御。'),
    (11058, 'GC_WOOD_DRAGON', '青龙藤', 'ATTACK', 'COMBAT', 'WOOD', 108, 42, 2, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '青龙藤破空而出，低耗金丹招式。'),
    (11059, 'GC_WOOD_VITAL', '万木生息', 'SUPPORT', 'HEAL', 'WOOD', -88, 48, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '万木生息，恢复大量气血。'),
    (11060, 'GC_WOOD_PILL', '丹木长生诀', 'PASSIVE', 'TUNA', 'WOOD', 0, 0, 0, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT('cultivationRatePercent', 5, 'mp', 18), 1, '丹木长生，提升修炼效率与灵力。'),
    (11061, 'GC_WATER_TIDE', '丹潮斩', 'ATTACK', 'COMBAT', 'WATER', 112, 44, 2, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '丹潮化刃，攻势连绵。'),
    (11062, 'GC_WATER_RETURN', '潮回归元', 'SUPPORT', 'HEAL', 'WATER', -100, 54, 4, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '潮汐回元，治疗量高但冷却较长。'),
    (11063, 'GC_WATER_MIRROR', '水镜丹心诀', 'PASSIVE', 'MIND', 'WATER', 0, 0, 0, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT('mp', 22, 'defense', 3), 1, '水镜照心，提升灵力与防御。'),
    (11064, 'GC_FIRE_BURN', '丹火焚影', 'ATTACK', 'COMBAT', 'FIRE', 140, 60, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '丹火焚影，金丹期高爆发。'),
    (11065, 'GC_FIRE_PRISON', '火牢锁身', 'CONTROL', 'COMBAT', 'FIRE', 118, 52, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '火牢困身，造成伤害并短暂控制。'),
    (11066, 'GC_FIRE_SUN', '丹火真阳诀', 'PASSIVE', 'COMBAT', 'FIRE', 0, 0, 0, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT('attack', 4, 'mp', 16), 1, '真阳温养金丹，提升攻击与灵力。'),
    (11067, 'GC_EARTH_PILLAR', '地脉丹柱', 'ATTACK', 'COMBAT', 'EARTH', 124, 50, 2, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '地脉丹柱突起，压制敌身。'),
    (11068, 'GC_EARTH_DOMAIN', '厚土丹域', 'DEFENSE', 'DEFENSE', 'EARTH', 0, 46, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '厚土丹域护住周身。'),
    (11069, 'GC_EARTH_MOUNTAIN', '山岳金丹诀', 'PASSIVE', 'BODY', 'EARTH', 0, 0, 0, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT('hp', 30, 'defense', 4), 1, '山岳入丹，提升气血与防御。'),
    (11070, 'GC_THUNDER_JUDGMENT', '丹雷裁影', 'ATTACK', 'COMBAT', 'THUNDER', 154, 68, 4, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '丹雷裁影，爆发极高。'),
    (11071, 'GC_THUNDER_CHAIN', '雷锁三息', 'CONTROL', 'COMBAT', 'THUNDER', 128, 58, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '雷链锁身，兼具伤害与眩晕。'),
    (11072, 'GC_THUNDER_CORE', '雷丹炼神诀', 'PASSIVE', 'MIND', 'THUNDER', 0, 0, 0, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT('attack', 4, 'mp', 20), 1, '雷丹炼神，提升攻击与灵力。'),
    (11073, 'GC_WIND_SKY', '天风切', 'ATTACK', 'COMBAT', 'WIND', 132, 56, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '天风切开护体灵光。'),
    (11074, 'GC_WIND_CAGE', '风牢术', 'CONTROL', 'COMBAT', 'WIND', 110, 48, 2, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '风牢束身，低冷却控制。'),
    (11075, 'GC_WIND_CLOUD', '云风丹息诀', 'PASSIVE', 'TUNA', 'WIND', 0, 0, 0, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT('attack', 3, 'cultivationRatePercent', 4), 1, '云风入丹息，提升攻击与修炼效率。'),
    (11076, 'GC_ICE_MOON', '冰月斩', 'ATTACK', 'COMBAT', 'ICE', 126, 54, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '冰月斩落，攻势沉稳。'),
    (11077, 'GC_ICE_CRYSTAL', '玄晶丹甲', 'DEFENSE', 'DEFENSE', 'ICE', 0, 50, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '玄晶结甲，抵御金丹攻势。'),
    (11078, 'GC_ICE_SOUL', '冰魄丹魂诀', 'PASSIVE', 'MIND', 'ICE', 0, 0, 0, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT('mp', 20, 'defense', 4), 1, '冰魄护住丹魂，提升灵力与防御。'),
    (11079, 'GC_MIXED_ORBIT', '混元丹轮', 'ATTACK', 'COMBAT', 'MIXED', 142, 64, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '混元丹轮压下，综合爆发。'),
    (11080, 'GC_MIXED_FLOW', '丹轮回息', 'SUPPORT', 'HEAL', 'MIXED', -84, 46, 3, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT(), 1, '丹轮回息，稳定治疗。'),
    (11081, 'GC_MIXED_PILL', '混元丹经', 'PASSIVE', 'TUNA', 'MIXED', 0, 0, 0, 'GOLDEN_CORE', 0, 0, 0, 0, JSON_OBJECT('hp', 24, 'mp', 24, 'cultivationRatePercent', 4), 1, '混元丹经兼顾气血、灵力与修炼效率。'),
    (11082, 'NS_METAL_SOUL_SWORD', '元金魂剑', 'ATTACK', 'COMBAT', 'METAL', 180, 78, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '元婴神识驭金成剑，威力稳定。'),
    (11083, 'NS_METAL_SOUL_WARD', '元金神甲', 'DEFENSE', 'DEFENSE', 'METAL', 0, 70, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '元金神甲护住元婴本体。'),
    (11084, 'NS_METAL_SOUL_SEAL', '元金魂印诀', 'PASSIVE', 'COMBAT', 'METAL', 0, 0, 0, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT('attack', 5, 'defense', 5), 1, '元金魂印提升攻击与防御。'),
    (11085, 'NS_WOOD_WORLD_TREE', '灵木法相', 'ATTACK', 'COMBAT', 'WOOD', 170, 72, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '灵木法相挥击，消耗较低。'),
    (11086, 'NS_WOOD_SOUL_RETURN', '木灵返魂', 'SUPPORT', 'HEAL', 'WOOD', -135, 78, 4, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '木灵返魂，恢复大量气血。'),
    (11087, 'NS_WOOD_SOUL_BREATH', '万木元婴诀', 'PASSIVE', 'TUNA', 'WOOD', 0, 0, 0, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT('cultivationRatePercent', 7, 'mp', 30), 1, '万木滋养元婴，提升修炼效率与灵力。'),
    (11088, 'NS_WATER_SEA_SOUL', '沧海魂潮', 'ATTACK', 'COMBAT', 'WATER', 176, 74, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '沧海魂潮冲刷敌身。'),
    (11089, 'NS_WATER_LIFE_TIDE', '归海续命', 'SUPPORT', 'HEAL', 'WATER', -150, 86, 4, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '归海续命，治疗极高。'),
    (11090, 'NS_WATER_SOUL_MIRROR', '海镜元神诀', 'PASSIVE', 'MIND', 'WATER', 0, 0, 0, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT('mp', 36, 'defense', 5), 1, '海镜照元神，提升灵力与防御。'),
    (11091, 'NS_FIRE_SUNFALL', '日陨真火', 'ATTACK', 'COMBAT', 'FIRE', 210, 94, 4, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '真火如日陨落，元婴高爆发。'),
    (11092, 'NS_FIRE_SOUL_PRISON', '业火魂牢', 'CONTROL', 'COMBAT', 'FIRE', 178, 82, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '业火困魂，造成伤害并眩晕。'),
    (11093, 'NS_FIRE_SOUL_CORE', '真火元婴诀', 'PASSIVE', 'COMBAT', 'FIRE', 0, 0, 0, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT('attack', 6, 'mp', 28), 1, '真火温养元婴，提升攻击与灵力。'),
    (11094, 'NS_EARTH_CONTINENT', '山河镇魂', 'ATTACK', 'COMBAT', 'EARTH', 192, 84, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '山河之势镇压神魂。'),
    (11095, 'NS_EARTH_SOUL_DOMAIN', '山河法域', 'DEFENSE', 'DEFENSE', 'EARTH', 0, 78, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '山河法域护住元婴。'),
    (11096, 'NS_EARTH_SOUL_BODY', '山河元体诀', 'PASSIVE', 'BODY', 'EARTH', 0, 0, 0, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT('hp', 46, 'defense', 6), 1, '山河元体提升气血与防御。'),
    (11097, 'NS_THUNDER_TRIB', '天劫雷枪', 'ATTACK', 'COMBAT', 'THUNDER', 230, 108, 4, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '引天劫成枪，爆发最高。'),
    (11098, 'NS_THUNDER_CAGE', '劫雷锁神', 'CONTROL', 'COMBAT', 'THUNDER', 190, 96, 4, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '劫雷锁神，强伤害并眩晕。'),
    (11099, 'NS_THUNDER_SOUL', '雷劫元神诀', 'PASSIVE', 'MIND', 'THUNDER', 0, 0, 0, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT('attack', 6, 'mp', 34), 1, '雷劫淬炼元神，提升攻击与灵力。'),
    (11100, 'NS_WIND_VOID_CUT', '虚风裂空', 'ATTACK', 'COMBAT', 'WIND', 202, 90, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '虚风裂空，出手迅捷。'),
    (11101, 'NS_WIND_VOID_BIND', '虚风缚神', 'CONTROL', 'COMBAT', 'WIND', 168, 76, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '虚风缚神，低耗控制。'),
    (11102, 'NS_WIND_SOUL_STEP', '虚风元婴诀', 'PASSIVE', 'TUNA', 'WIND', 0, 0, 0, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT('attack', 5, 'cultivationRatePercent', 6), 1, '虚风入元婴，提升攻击与修炼效率。'),
    (11103, 'NS_ICE_ABSOLUTE', '绝寒魂刃', 'ATTACK', 'COMBAT', 'ICE', 196, 88, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '绝寒魂刃斩入神魂。'),
    (11104, 'NS_ICE_SOUL_ARMOR', '玄冥魂甲', 'DEFENSE', 'DEFENSE', 'ICE', 0, 82, 4, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '玄冥魂甲，重型防御。'),
    (11105, 'NS_ICE_SOUL_HEART', '玄冥元神诀', 'PASSIVE', 'MIND', 'ICE', 0, 0, 0, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT('mp', 34, 'defense', 6), 1, '玄冥护元神，提升灵力与防御。'),
    (11106, 'NS_MIXED_PRIMORDIAL', '太虚混元印', 'ATTACK', 'COMBAT', 'MIXED', 218, 102, 4, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '太虚混元印压下，综合高爆发。'),
    (11107, 'NS_MIXED_SOUL_BALANCE', '太虚调魂', 'SUPPORT', 'HEAL', 'MIXED', -128, 72, 3, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT(), 1, '太虚调魂，低冷却元婴治疗。'),
    (11108, 'NS_MIXED_SOUL_CYCLE', '太虚混元经', 'PASSIVE', 'TUNA', 'MIXED', 0, 0, 0, 'NASCHANT_SOUL', 0, 0, 0, 0, JSON_OBJECT('hp', 38, 'mp', 38, 'cultivationRatePercent', 5), 1, '太虚混元经兼顾气血、灵力与修炼效率。')
ON DUPLICATE KEY UPDATE
    name = VALUES(name), type = VALUES(type), path_type = VALUES(path_type), element = VALUES(element),
    damage = VALUES(damage), mp_cost = VALUES(mp_cost), cooldown = VALUES(cooldown),
    realm_required = VALUES(realm_required), passive_effect_json = VALUES(passive_effect_json),
    enabled = VALUES(enabled), description = VALUES(description);

UPDATE skill
SET
    learn_exp = CASE realm_required
        WHEN 'QI_REFINING' THEN ROUND(180 * CASE type WHEN 'CONTROL' THEN 1.05 WHEN 'DEFENSE' THEN 0.90 WHEN 'SUPPORT' THEN 0.95 WHEN 'PASSIVE' THEN 1.15 ELSE 1.00 END)
        WHEN 'FOUNDATION' THEN ROUND(420 * CASE type WHEN 'CONTROL' THEN 1.05 WHEN 'DEFENSE' THEN 0.90 WHEN 'SUPPORT' THEN 0.95 WHEN 'PASSIVE' THEN 1.15 ELSE 1.00 END)
        WHEN 'GOLDEN_CORE' THEN ROUND(820 * CASE type WHEN 'CONTROL' THEN 1.05 WHEN 'DEFENSE' THEN 0.90 WHEN 'SUPPORT' THEN 0.95 WHEN 'PASSIVE' THEN 1.15 ELSE 1.00 END)
        WHEN 'NASCHANT_SOUL' THEN ROUND(1500 * CASE type WHEN 'CONTROL' THEN 1.05 WHEN 'DEFENSE' THEN 0.90 WHEN 'SUPPORT' THEN 0.95 WHEN 'PASSIVE' THEN 1.15 ELSE 1.00 END)
        ELSE learn_exp
    END,
    learn_spirit_stone = ROUND((CASE realm_required
        WHEN 'QI_REFINING' THEN 180
        WHEN 'FOUNDATION' THEN 420
        WHEN 'GOLDEN_CORE' THEN 820
        WHEN 'NASCHANT_SOUL' THEN 1500
        ELSE learn_exp
    END) * CASE type WHEN 'CONTROL' THEN 1.05 WHEN 'DEFENSE' THEN 0.90 WHEN 'SUPPORT' THEN 0.95 WHEN 'PASSIVE' THEN 1.15 ELSE 1.00 END / 4),
    upgrade_exp_base = ROUND((CASE realm_required
        WHEN 'QI_REFINING' THEN 180 * 0.60
        WHEN 'FOUNDATION' THEN 420 * 0.45
        WHEN 'GOLDEN_CORE' THEN 820 * 0.35
        WHEN 'NASCHANT_SOUL' THEN 1500 * 0.30
        ELSE upgrade_exp_base
    END) * CASE type WHEN 'CONTROL' THEN 1.05 WHEN 'DEFENSE' THEN 0.90 WHEN 'SUPPORT' THEN 0.95 WHEN 'PASSIVE' THEN 1.15 ELSE 1.00 END),
    upgrade_spirit_stone_base = ROUND((CASE realm_required
        WHEN 'QI_REFINING' THEN 180 * 0.60
        WHEN 'FOUNDATION' THEN 420 * 0.45
        WHEN 'GOLDEN_CORE' THEN 820 * 0.35
        WHEN 'NASCHANT_SOUL' THEN 1500 * 0.30
        ELSE upgrade_exp_base
    END) * CASE type WHEN 'CONTROL' THEN 1.05 WHEN 'DEFENSE' THEN 0.90 WHEN 'SUPPORT' THEN 0.95 WHEN 'PASSIVE' THEN 1.15 ELSE 1.00 END / 4)
WHERE id BETWEEN 11001 AND 11108;

-- 主动主效果：攻击/控制使用 DAMAGE，治疗使用 HEAL，防御使用 SHIELD。
INSERT INTO skill_effect (
    id, skill_id, scope, trigger_timing, target, effect_type, stat_key,
    base_value, value_per_level, percent_value, percent_per_level,
    duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled
)
SELECT
    5600000000000000000 + ROW_NUMBER() OVER (ORDER BY s.id) AS id,
    s.id,
    'ACTIVE',
    'ON_HIT',
    CASE WHEN s.type IN ('SUPPORT', 'DEFENSE') OR s.damage < 0 THEN 'SELF' ELSE 'ENEMY' END,
    CASE
        WHEN s.type = 'SUPPORT' OR s.damage < 0 THEN 'HEAL'
        WHEN s.type = 'DEFENSE' THEN 'SHIELD'
        ELSE 'DAMAGE'
    END,
    NULL,
    CASE
        WHEN s.type = 'DEFENSE' THEN GREATEST(12, ROUND(s.mp_cost * 0.55))
        ELSE ABS(s.damage)
    END,
    0,
    0,
    CASE WHEN s.type = 'DEFENSE' THEN 8 ELSE 12 END,
    CASE WHEN s.type = 'DEFENSE' THEN 1 ELSE 0 END,
    0,
    100,
    1,
    10,
    '由技能基础字段迁移生成的主动主效果',
    1
FROM skill s
WHERE s.type <> 'PASSIVE'
  AND s.enabled = 1;

-- 控制技能附加 1 回合眩晕。当前引擎会让目标本回合无法出手。
INSERT INTO skill_effect (
    id, skill_id, scope, trigger_timing, target, effect_type, stat_key,
    base_value, value_per_level, percent_value, percent_per_level,
    duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled
)
SELECT
    5700000000000000000 + ROW_NUMBER() OVER (ORDER BY s.id) AS id,
    s.id,
    'ACTIVE',
    'ON_HIT',
    'ENEMY',
    'CONTROL',
    'STUN',
    0,
    0,
    0,
    0,
    1,
    0,
    100,
    1,
    20,
    '控制技能附加眩晕',
    1
FROM skill s
WHERE s.type = 'CONTROL'
  AND s.enabled = 1;

-- 被动效果从兼容 JSON 拆成结构化行；运行时代码优先读取 skill_effect。
INSERT INTO skill_effect (
    id, skill_id, scope, trigger_timing, target, effect_type, stat_key,
    base_value, value_per_level, percent_value, percent_per_level,
    duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled
)
SELECT
    5800000000000000000 + ROW_NUMBER() OVER (ORDER BY passive.skill_id, passive.priority) AS id,
    passive.skill_id,
    'PASSIVE',
    'ON_EQUIP',
    'SELF',
    'STAT_BONUS',
    passive.stat_key,
    passive.value,
    passive.value,
    0,
    0,
    0,
    0,
    100,
    1,
    passive.priority,
    '由被动配置迁移生成',
    1
FROM (
    SELECT id AS skill_id, 'HP' AS stat_key, CAST(JSON_UNQUOTE(JSON_EXTRACT(passive_effect_json, '$.hp')) AS SIGNED) AS value, 10 AS priority FROM skill WHERE JSON_EXTRACT(passive_effect_json, '$.hp') IS NOT NULL
    UNION ALL
    SELECT id, 'MP', CAST(JSON_UNQUOTE(JSON_EXTRACT(passive_effect_json, '$.mp')) AS SIGNED), 20 FROM skill WHERE JSON_EXTRACT(passive_effect_json, '$.mp') IS NOT NULL
    UNION ALL
    SELECT id, 'ATTACK', CAST(JSON_UNQUOTE(JSON_EXTRACT(passive_effect_json, '$.attack')) AS SIGNED), 30 FROM skill WHERE JSON_EXTRACT(passive_effect_json, '$.attack') IS NOT NULL
    UNION ALL
    SELECT id, 'DEFENSE', CAST(JSON_UNQUOTE(JSON_EXTRACT(passive_effect_json, '$.defense')) AS SIGNED), 40 FROM skill WHERE JSON_EXTRACT(passive_effect_json, '$.defense') IS NOT NULL
    UNION ALL
    SELECT id, 'CULTIVATION_RATE', CAST(JSON_UNQUOTE(JSON_EXTRACT(passive_effect_json, '$.cultivationRatePercent')) AS SIGNED), 50 FROM skill WHERE JSON_EXTRACT(passive_effect_json, '$.cultivationRatePercent') IS NOT NULL
    UNION ALL
    SELECT id, 'BREAKTHROUGH_RATE', CAST(JSON_UNQUOTE(JSON_EXTRACT(passive_effect_json, '$.breakthroughRatePercent')) AS SIGNED), 60 FROM skill WHERE JSON_EXTRACT(passive_effect_json, '$.breakthroughRatePercent') IS NOT NULL
    UNION ALL
    SELECT id, 'EXPLORE_RISK', CAST(JSON_UNQUOTE(JSON_EXTRACT(passive_effect_json, '$.exploreRiskReduction')) AS SIGNED), 70 FROM skill WHERE JSON_EXTRACT(passive_effect_json, '$.exploreRiskReduction') IS NOT NULL
) passive
WHERE passive.value IS NOT NULL
  AND passive.value > 0;

-- 旧被动 JSON 已完整迁移到 skill_effect，删除配置双来源。
ALTER TABLE skill DROP COLUMN passive_effect_json;
