SET @profile_text_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'npc_template'
      AND COLUMN_NAME = 'profile_text'
);
SET @profile_text_sql := IF(@profile_text_exists = 0,
    'ALTER TABLE npc_template ADD COLUMN profile_text VARCHAR(512) NOT NULL DEFAULT ''''',
    'SELECT 1'
);
PREPARE profile_text_stmt FROM @profile_text_sql;
EXECUTE profile_text_stmt;
DEALLOCATE PREPARE profile_text_stmt;

SET @opening_line_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'npc_template'
      AND COLUMN_NAME = 'opening_line'
);
SET @opening_line_sql := IF(@opening_line_exists = 0,
    'ALTER TABLE npc_template ADD COLUMN opening_line VARCHAR(255) NOT NULL DEFAULT ''''',
    'SELECT 1'
);
PREPARE opening_line_stmt FROM @opening_line_sql;
EXECUTE opening_line_stmt;
DEALLOCATE PREPARE opening_line_stmt;

SET @defeat_line_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'npc_template'
      AND COLUMN_NAME = 'defeat_line'
);
SET @defeat_line_sql := IF(@defeat_line_exists = 0,
    'ALTER TABLE npc_template ADD COLUMN defeat_line VARCHAR(255) NOT NULL DEFAULT ''''',
    'SELECT 1'
);
PREPARE defeat_line_stmt FROM @defeat_line_sql;
EXECUTE defeat_line_stmt;
DEALLOCATE PREPARE defeat_line_stmt;

SET @victory_line_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'npc_template'
      AND COLUMN_NAME = 'victory_line'
);
SET @victory_line_sql := IF(@victory_line_exists = 0,
    'ALTER TABLE npc_template ADD COLUMN victory_line VARCHAR(255) NOT NULL DEFAULT ''''',
    'SELECT 1'
);
PREPARE victory_line_stmt FROM @victory_line_sql;
EXECUTE victory_line_stmt;
DEALLOCATE PREPARE victory_line_stmt;

INSERT INTO skill (id, code, name, type, element, damage, mp_cost, cooldown, realm_required, description)
VALUES
    (1001, 'BASIC_SWORD_QI', '基础剑气', 'ATTACK', 'METAL', 32, 8, 1, 'QI_REFINING', '凝气成刃，适合练气期修士反复打磨。'),
    (1002, 'WOOD_HEALING', '青木回春', 'SUPPORT', 'WOOD', -26, 12, 3, 'QI_REFINING', '引青木生机修复伤势。'),
    (1003, 'FIRE_BURST', '烈火诀', 'ATTACK', 'FIRE', 46, 16, 2, 'QI_REFINING', '爆发火行灵力，造成更高伤害。'),
    (1004, 'WATER_SHIELD', '水幕护身', 'DEFENSE', 'WATER', 0, 14, 3, 'QI_REFINING', '以水幕卸力，短时间提升防御。'),
    (1005, 'THUNDER_STRIKE', '掌心雷', 'ATTACK', 'THUNDER', 68, 28, 3, 'FOUNDATION', '筑基后可稳定引雷攻敌。'),
    (1006, 'GOLDEN_CORE_PRESSURE', '金丹威压', 'CONTROL', 'METAL', 52, 34, 4, 'GOLDEN_CORE', '以金丹灵压压制低阶修士。'),
    (1007, 'BASIC_CLAW', '撕咬', 'ATTACK', 'BEAST', 24, 0, 1, 'QI_REFINING', '低阶妖兽的本能攻击。')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    element = VALUES(element),
    damage = VALUES(damage),
    mp_cost = VALUES(mp_cost),
    cooldown = VALUES(cooldown),
    realm_required = VALUES(realm_required),
    description = VALUES(description);

INSERT INTO map_region (id, code, name, region_type, min_realm, cultivation_rate, risk_level, description)
VALUES
    (2001, 'OUTER_SECT_HILL', '外门山坡', 'SAFE', 'QI_REFINING', 1.00, 1, '外门弟子的日常修炼地，灵气稀薄但安全。'),
    (2002, 'SPIRIT_FIELD', '灵田', 'RESOURCE', 'QI_REFINING', 1.20, 2, '宗门灵田，偶有低阶妖兽骚扰。'),
    (2003, 'MIST_FOREST', '迷雾林', 'WILD', 'QI_REFINING', 1.45, 4, '雾气常年不散，适合采药，也容易遭遇妖兽。'),
    (2004, 'CAVE_ABODE', '临时洞府', 'CULTIVATION', 'FOUNDATION', 1.85, 3, '筑基修士租用的静修洞府。'),
    (2005, 'ANCIENT_RUINS', '上古遗迹', 'DUNGEON', 'FOUNDATION', 2.20, 7, '传闻藏有残缺功法，危险与机缘并存。')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_type = VALUES(region_type),
    min_realm = VALUES(min_realm),
    cultivation_rate = VALUES(cultivation_rate),
    risk_level = VALUES(risk_level),
    description = VALUES(description);

INSERT INTO world_state_template (id, code, name, summary, modifier_json, weight, enabled)
VALUES
    (2101, 'AURA_TIDE', '灵气潮汐', '天地灵气顺行，闭关吐纳更易形成周天。', JSON_OBJECT('cultivationRateMultiplier', 1.12, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.00, 'explorationRiskMultiplier', 0.95, 'rareDropChanceMultiplier', 1.00), 3, 1),
    (2102, 'BEAST_RESTLESS', '妖兽躁动', '山野妖气翻涌，战斗收益略有提升，外出需更谨慎。', JSON_OBJECT('cultivationRateMultiplier', 0.98, 'battleRewardMultiplier', 1.12, 'explorationRewardMultiplier', 1.00, 'explorationRiskMultiplier', 1.15, 'rareDropChanceMultiplier', 1.18), 2, 1),
    (2103, 'MARKET_BOOM', '坊市繁荣', '行商往来频繁，探索时更容易遇到有价值的线索。', JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.10, 'explorationRiskMultiplier', 0.90, 'rareDropChanceMultiplier', 1.05), 2, 1),
    (2104, 'SECRET_REALM_GLOW', '秘境显化', '远处古碑微光不散，探索机缘比往日更活跃。', JSON_OBJECT('cultivationRateMultiplier', 1.03, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.15, 'explorationRiskMultiplier', 0.85, 'rareDropChanceMultiplier', 1.30), 1, 1),
    (2105, 'CALM_SKY', '天象平稳', '今日天地气机平顺，适合按部就班修行。', JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.00, 'explorationRiskMultiplier', 1.00, 'rareDropChanceMultiplier', 1.00), 3, 1)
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
    (4006, 3005, 2005, 1, 1800)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id),
    region_id = VALUES(region_id),
    max_count = VALUES(max_count),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, reward_json, enabled)
VALUES
    (5001, 'DAILY_EXPLORE_1', '完成一次区域探索', 'EXPLORE', 1, JSON_OBJECT('exp', 80, 'spiritStone', 20, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_HEAL_PILL', 'quantity', 1))), 1),
    (5002, 'DAILY_BATTLE_1', '赢得一次 NPC 战斗', 'BATTLE', 1, JSON_OBJECT('exp', 120, 'spiritStone', 30, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1), JSON_OBJECT('code', 'IRONWOOD_SWORD', 'quantity', 1))), 1),
    (5003, 'DAILY_USE_PILL_1', '服用一次丹药', 'USE_PILL', 1, JSON_OBJECT('exp', 60, 'spiritStone', 15), 1),
    (5004, 'DAILY_SKILL_1', '学习或升级一次功法', 'LEARN_SKILL', 1, JSON_OBJECT('exp', 90, 'spiritStone', 25), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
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
    (6101, 'IRONWOOD_SWORD', '铁木剑', 'EQUIPMENT', 'COMMON', 'QI_REFINING', JSON_OBJECT('slot', 'WEAPON', 'attack', 6), '灰鬃狼妖、灵田任务', '以铁木炼成的低阶法器，能稳定导出剑气。', 1),
    (6102, 'SPIRIT_VINE_ROBE', '青藤法袍', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'ARMOR', 'hp', 24, 'defense', 4), '守药灵傀、迷雾林', '藤纹中藏着温和灵力，能护住经脉与要害。', 1),
    (6103, 'MIST_JADE_CHARM', '雾玉护符', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'mp', 30, 'defense', 3), '上古遗迹、散修劫客', '雾玉内含微弱神识回响，适合筑基后温养。', 1),
    (6104, 'STONE_SKIN_BOOTS', '石皮步履', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'BOOTS', 'hp', 18, 'defense', 2), '石皮山豕', '以山豕石皮缝制的步履，沉重但护身。', 1),
    (6105, 'RUIN_EDGE_SWORD', '残碑剑', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'WEAPON', 'attack', 14, 'mp', 12), '遗迹剑影', '残碑剑痕炼成的短剑，出鞘时有微弱碑鸣。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
    description = VALUES(description),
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
    )
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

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
    (8011, 'RARE_TREASURE_HOLDER', '奇珍入匣', 'EPIC', JSON_OBJECT('attack', 3, 'mp', 12), '探索获得一件稀有装备奖励', 1)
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
    (8111, 'RARE_EXPLORE_TREASURE', '奇珍入手', 'RARE_DROP', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('rewardItem', 'RUIN_EDGE_SWORD', 'success', 'true')), JSON_OBJECT('exp', 160, 'spiritStone', 35), 'RARE_TREASURE_HOLDER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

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

INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9001, 'SECT_FIELD_DUTY', '照看宗门灵田', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 80, 'spiritStone', 12, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))), 20, 1),
    (9002, 'SECT_PATROL_MIST', '巡查迷雾林边界', 'PATROL', JSON_OBJECT(), JSON_OBJECT('exp', 120, 'spiritStone', 20), 30, 1),
    (9003, 'SECT_DONATE_STONES', '上缴灵石供奉', 'DONATE', JSON_OBJECT('spiritStone', 30), JSON_OBJECT('exp', 50), 45, 1)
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
    (9104, 2, 6010, 120, 2, 1)
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);
