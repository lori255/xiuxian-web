INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds)
VALUES
    (3014, 'CORE_PATTERN_WARDEN', '丹纹守影', 'GUARDIAN', 'GOLDEN_CORE', 1, 560, 230, 55, 38,
        JSON_ARRAY('CORE_PATTERN_GUARD', 'GOLDEN_CORE_PRESSURE', 'BASIC_SWORD_QI'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_55', 'action', 'CORE_PATTERN_GUARD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'GOLDEN_CORE_PRESSURE'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 160, 'max', 245), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.30), JSON_OBJECT('item', 'BRINE_SPIRIT_INK', 'chance', 0.22), JSON_OBJECT('item', 'CORE_PATTERN_TALISMAN', 'chance', 0.05)),
        '照影台丹纹反复摹刻后凝出的守影，比丹光照影更擅长以护身纹路拖慢攻势。',
        '丹纹守影抬起半透明手臂，细密金纹在身前一圈圈扣合。',
        '守影身上的丹纹断成碎光，余下几缕潮墨气息散入石缝。',
        '丹纹守影借护身纹路挡住攻势，反压的金丹灵压逼得你气息一滞。',
        2400)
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
    (4015, 3014, 2005, 1, 2400)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id),
    region_id = VALUES(region_id),
    max_count = VALUES(max_count),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8040, 'CORE_PATTERN_BREAKER', '破纹定影', 'EPIC', JSON_OBJECT('attack', 3, 'defense', 3, 'mp', 14), '击败丹纹守影', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8140, 'CORE_PATTERN_WARDEN_WIN', '破纹定影', 'BATTLE', JSON_OBJECT('actionType', 'BATTLE', 'targetCount', 1, 'detail', JSON_OBJECT('npc', 'CORE_PATTERN_WARDEN')), JSON_OBJECT('exp', 420, 'spiritStone', 112, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_BREAKER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
