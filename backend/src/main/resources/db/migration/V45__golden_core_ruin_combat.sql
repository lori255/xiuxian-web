INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds)
VALUES
    (3013, 'CORE_LIGHT_SHADE', '丹光照影', 'ELITE', 'GOLDEN_CORE', 1, 520, 210, 58, 32,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'BASIC_SWORD_QI', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'GOLDEN_CORE_PRESSURE'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 145, 'max', 230), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.26), JSON_OBJECT('item', 'CORE_PRESSURE_PILL', 'chance', 0.08)),
        '金丹照影台附近偶尔凝出的灵压残影，会照见修士金丹初成时的破绽。',
        '丹光照影在断碑前凝成半身金影，周围碎光像细雨般落下。',
        '金影散作一圈丹光碎屑，碑面上的灵压也随之平复。',
        '照影压下金丹灵威，你的护体灵光被逼得层层内缩。',
        2100)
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
    (4014, 3013, 2005, 1, 2100)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id),
    region_id = VALUES(region_id),
    max_count = VALUES(max_count),
    respawn_seconds = VALUES(respawn_seconds);
