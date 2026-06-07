-- V34 世界 Boss 轮换扩充 + 去地图境界锁开关：
--   1) 新增金丹/元婴两只世界 Boss 模板及其战斗用 npc_template（npc_type=WORLD_BOSS）。
--      配合 WorldBossService.nextRotationTemplate：每次刷新按 id 轮换，各境界 Boss 依次现世。
--      高贡献档位奖励含对应境界装备（装备计入世界 Boss 产出）。
--   2) 显式登记 world.route.realm_lock_enabled=0：地图不再按境界硬性封锁（难度交给战斗等级压制）。

-- 1) 地图境界锁开关（默认 0=关闭；置 1 可恢复旧的按境界封路）
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('world.route.realm_lock_enabled', '0', '是否按境界封锁地图路线（0=关闭，难度由战斗等级压制承担；1=开启旧封锁）', 1)
ON DUPLICATE KEY UPDATE description = VALUES(description), enabled = VALUES(enabled);

-- 2) 世界 Boss 战斗用 npc_template（npc_type=WORLD_BOSS，本体血量由世界 Boss 阶段血量承载，房间战斗只记录本场伤害）
INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds)
VALUES
    (12002, 'WORLD_BOSS_CLOUDFORGE_FLAME_SOVEREIGN', '云炉炎君', 'WORLD_BOSS', 'GOLDEN_CORE', 9, 4200, 320, 88, 46,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'EMBER_BLADE', 'EARTH_GUARD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'enemy_has_shield', 'action', 'GOLDEN_CORE_PRESSURE'), JSON_OBJECT('when', 'default', 'action', 'EMBER_BLADE'))),
        JSON_ARRAY(),
        '云炉天市深处炉火凝成的炎君虚体，本体气血由世界 Boss 阶段血量承载。', '云炉炎君自炉心升起，周身炉火翻腾成柱。', '炎君的炉火骤然黯淡，余烬仍在云炉间回旋。', '炎君炉火横扫，挑战者被灼浪逼退。', 3600),
    (12003, 'WORLD_BOSS_NETHER_ABYSS_KING', '冥渊鬼皇', 'WORLD_BOSS', 'NASCHANT_SOUL', 9, 6000, 400, 118, 64,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'THUNDER_STRIKE', 'EMBER_BLADE', 'WOOD_HEALING'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_30', 'action', 'WOOD_HEALING'), JSON_OBJECT('when', 'default', 'action', 'THUNDER_STRIKE'))),
        JSON_ARRAY(),
        '黄泉旧都地脉下苏醒的鬼皇残识，本体气血由世界 Boss 阶段血量承载。', '冥渊鬼皇睁开虚眼，万千怨魂向其汇聚成皇袍。', '鬼皇残识被打散，黄泉地脉的怨气随之沉降。', '鬼皇威压俯压而下，挑战者神魂剧震被逼退。', 5400)
ON DUPLICATE KEY UPDATE
    name = VALUES(name), npc_type = VALUES(npc_type), realm = VALUES(realm), realm_level = VALUES(realm_level),
    max_hp = VALUES(max_hp), max_mp = VALUES(max_mp), attack = VALUES(attack), defense = VALUES(defense),
    skills_json = VALUES(skills_json), decision_tree_json = VALUES(decision_tree_json), drop_table_json = VALUES(drop_table_json),
    profile_text = VALUES(profile_text), opening_line = VALUES(opening_line), defeat_line = VALUES(defeat_line),
    victory_line = VALUES(victory_line), respawn_seconds = VALUES(respawn_seconds);

-- 3) 金丹世界 Boss 模板（12002）
INSERT INTO world_boss_template (id, code, name, realm, max_hp, attack, defense, duration_hours, attack_cooldown_seconds, npc_template_id, contribution_reward_json, enabled)
VALUES (
    12002, 'CLOUDFORGE_FLAME_SOVEREIGN', '云炉炎君', 'GOLDEN_CORE', 520000, 88, 46, 72, 60, 12002,
    JSON_ARRAY(
        JSON_OBJECT('code', 'PARTICIPATE', 'label', '参与', 'minDamage', 1, 'reward', JSON_OBJECT('exp', 220, 'spiritStone', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1)))),
        JSON_OBJECT('code', 'ASSIST', 'label', '协战', 'minPercent', 0.5, 'reward', JSON_OBJECT('exp', 420, 'spiritStone', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2)))),
        JSON_OBJECT('code', 'MAIN_FORCE', 'label', '主力', 'minPercent', 2, 'reward', JSON_OBJECT('exp', 760, 'spiritStone', 220, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 3), JSON_OBJECT('code', 'CORE_REVIVE_PILL', 'quantity', 1)))),
        JSON_OBJECT('code', 'HEAVY_HIT', 'label', '重创', 'minPercent', 5, 'reward', JSON_OBJECT('exp', 1320, 'spiritStone', 420, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 5), JSON_OBJECT('code', 'CORE_TREAD_BOOTS', 'quantity', 1)))),
        JSON_OBJECT('code', 'VANQUISH', 'label', '斩魔', 'minPercent', 10, 'reward', JSON_OBJECT('exp', 2100, 'spiritStone', 700, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 8), JSON_OBJECT('code', 'CORE_GUARD_ARMOR', 'quantity', 1))))
    ), 1
) ON DUPLICATE KEY UPDATE
    name = VALUES(name), realm = VALUES(realm), max_hp = VALUES(max_hp), attack = VALUES(attack), defense = VALUES(defense),
    duration_hours = VALUES(duration_hours), attack_cooldown_seconds = VALUES(attack_cooldown_seconds),
    npc_template_id = VALUES(npc_template_id), contribution_reward_json = VALUES(contribution_reward_json), enabled = VALUES(enabled);

-- 4) 元婴世界 Boss 模板（12003）
INSERT INTO world_boss_template (id, code, name, realm, max_hp, attack, defense, duration_hours, attack_cooldown_seconds, npc_template_id, contribution_reward_json, enabled)
VALUES (
    12003, 'NETHER_ABYSS_KING', '冥渊鬼皇', 'NASCHANT_SOUL', 1080000, 118, 64, 72, 60, 12003,
    JSON_ARRAY(
        JSON_OBJECT('code', 'PARTICIPATE', 'label', '参与', 'minDamage', 1, 'reward', JSON_OBJECT('exp', 420, 'spiritStone', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VOID_SOUL_CRYSTAL', 'quantity', 1)))),
        JSON_OBJECT('code', 'ASSIST', 'label', '协战', 'minPercent', 0.5, 'reward', JSON_OBJECT('exp', 760, 'spiritStone', 220, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VOID_SOUL_CRYSTAL', 'quantity', 2)))),
        JSON_OBJECT('code', 'MAIN_FORCE', 'label', '主力', 'minPercent', 2, 'reward', JSON_OBJECT('exp', 1280, 'spiritStone', 360, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VOID_SOUL_CRYSTAL', 'quantity', 3), JSON_OBJECT('code', 'NASCENT_REVIVE_PILL', 'quantity', 1)))),
        JSON_OBJECT('code', 'HEAVY_HIT', 'label', '重创', 'minPercent', 5, 'reward', JSON_OBJECT('exp', 2200, 'spiritStone', 680, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VOID_SOUL_CRYSTAL', 'quantity', 5), JSON_OBJECT('code', 'NASCENT_STARTREAD_BOOTS', 'quantity', 1)))),
        JSON_OBJECT('code', 'VANQUISH', 'label', '斩魔', 'minPercent', 10, 'reward', JSON_OBJECT('exp', 3600, 'spiritStone', 1100, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VOID_SOUL_CRYSTAL', 'quantity', 8), JSON_OBJECT('code', 'NASCENT_VOID_BLADE', 'quantity', 1))))
    ), 1
) ON DUPLICATE KEY UPDATE
    name = VALUES(name), realm = VALUES(realm), max_hp = VALUES(max_hp), attack = VALUES(attack), defense = VALUES(defense),
    duration_hours = VALUES(duration_hours), attack_cooldown_seconds = VALUES(attack_cooldown_seconds),
    npc_template_id = VALUES(npc_template_id), contribution_reward_json = VALUES(contribution_reward_json), enabled = VALUES(enabled);
