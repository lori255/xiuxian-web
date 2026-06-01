INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds)
VALUES
    (
        3015,
        'MINE_SWORD_TRIAL_SHADE',
        '矿槽试剑影',
        'GUARDIAN',
        'FOUNDATION',
        2,
        285,
        120,
        36,
        19,
        JSON_ARRAY('BASIC_SWORD_QI', 'CRACK_STONE_STRIKE', 'EARTH_GUARD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'CRACK_STONE_STRIKE'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 62, 'max', 115), JSON_OBJECT('item', 'BLACK_IRON_ORE', 'chance', 0.38), JSON_OBJECT('item', 'RUIN_SWORD_FRAGMENT', 'chance', 0.22), JSON_OBJECT('item', 'IRON_VEIN_CORE', 'chance', 0.08)),
        '黑石矿脉旧剑槽中沉下的短促剑影，会以矿气压住剑锋，检验新成的筑基剑器是否稳得住锋意。',
        '矿槽试剑影从矿壁剑痕里抽出半截暗锋，石屑沿着剑脊簌簌落下。',
        '试剑影被温锋剑意压回矿槽，裂缝里露出几枚温热黑铁矿。',
        '试剑影借矿气一压，你的剑锋偏开半寸，被迫退到矿道入口。',
        1500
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
    (4016, 3015, 2007, 1, 1500)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id),
    region_id = VALUES(region_id),
    max_count = VALUES(max_count),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5038, 'DAILY_MINE_SWORD_TRIAL_SHADE', '击破一次矿槽试剑影', 'BATTLE', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('npc', 'MINE_SWORD_TRIAL_SHADE')), JSON_OBJECT('exp', 185, 'spiritStone', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8080, 'MINE_SWORD_TRIAL_BREAKER', '矿槽试剑', 'RARE', JSON_OBJECT('attack', 3, 'mp', 5), '以矿槽温锋剑后续战力击破矿槽试剑影', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8180, 'MINE_SWORD_TRIAL_SHADE_WIN', '矿槽试剑', 'BATTLE', JSON_OBJECT('actionType', 'BATTLE', 'targetCount', 1, 'detail', JSON_OBJECT('npc', 'MINE_SWORD_TRIAL_SHADE')), JSON_OBJECT('exp', 235, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_TRIAL_BREAKER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
