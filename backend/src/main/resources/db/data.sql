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

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, respawn_seconds)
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
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 5, 'max', 15), JSON_OBJECT('item', 'wolf_fang', 'chance', 0.25)),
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
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_herb', 'chance', 0.45), JSON_OBJECT('item', 'spirit_stone', 'min', 18, 'max', 36)),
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
        JSON_ARRAY(JSON_OBJECT('item', 'foundation_manual_page', 'chance', 0.18), JSON_OBJECT('item', 'spirit_stone', 'min', 60, 'max', 120)),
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
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO npc_spawn (id, template_id, region_id, max_count, respawn_seconds)
VALUES
    (4001, 3001, 2002, 8, 180),
    (4002, 3001, 2003, 12, 160),
    (4003, 3002, 2003, 3, 600),
    (4004, 3003, 2005, 2, 1800)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id),
    region_id = VALUES(region_id),
    max_count = VALUES(max_count),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, reward_json, enabled)
VALUES
    (5001, 'DAILY_EXPLORE_1', '完成一次区域探索', 'EXPLORE', 1, JSON_OBJECT('exp', 80, 'spiritStone', 20, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_HEAL_PILL', 'quantity', 1))), 1),
    (5002, 'DAILY_BATTLE_1', '赢得一次 NPC 战斗', 'BATTLE', 1, JSON_OBJECT('exp', 120, 'spiritStone', 30, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1))), 1),
    (5003, 'DAILY_USE_PILL_1', '服用一次丹药', 'USE_PILL', 1, JSON_OBJECT('exp', 60, 'spiritStone', 15), 1)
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
    (6006, 'CLEAR_TOXIN_PILL', '清灵丹', 'PILL', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'CLEAR_PILL_TOXIN', 'value', 1))), '日常目标、灵田采集、后续炼丹', '化开丹田杂质，清除当前丹毒。', 1)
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
    )
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);
