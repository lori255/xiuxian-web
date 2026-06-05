SET @schema_name = DATABASE();

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE world_boss_template ADD COLUMN npc_template_id BIGINT NULL AFTER attack_cooldown_seconds',
        'SET @noop = 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'world_boss_template'
      AND COLUMN_NAME = 'npc_template_id'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE world_boss_attack_log ADD COLUMN battle_room_id VARCHAR(64) NULL AFTER player_id',
        'SET @noop = 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'world_boss_attack_log'
      AND COLUMN_NAME = 'battle_room_id'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE world_boss_attack_log ADD COLUMN settled TINYINT NOT NULL DEFAULT 1 AFTER boss_remaining_hp',
        'SET @noop = 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'world_boss_attack_log'
      AND COLUMN_NAME = 'settled'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'CREATE UNIQUE INDEX uk_world_boss_attack_room ON world_boss_attack_log (battle_room_id)',
        'SET @noop = 1'
    )
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'world_boss_attack_log'
      AND INDEX_NAME = 'uk_world_boss_attack_room'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO npc_template (
    id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds
) VALUES (
    12001,
    'WORLD_BOSS_MINE_ABYSS_TITAN',
    '裂矿渊傀',
    'WORLD_BOSS',
    'QI_REFINING',
    9,
    2200,
    520,
    58,
    20,
    JSON_ARRAY('BASIC_CLAW', 'BASIC_SWORD_QI'),
    JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'enemy_hp_lt_30', 'action', 'BASIC_CLAW'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))),
    JSON_ARRAY(),
    '世界灵潮凝成的裂矿巨傀，本体气血由世界 Boss 阶段血量承载，房间战斗只记录修士本场造成的有效伤害。',
    '裂矿渊傀踏碎矿脉，巨掌间灵纹灼亮。',
    '巨傀裂隙短暂黯淡，残余灵潮仍在世界各地回卷。',
    '裂矿渊傀震碎护体灵光，将挑战者逼退。',
    3600
) ON DUPLICATE KEY UPDATE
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

UPDATE world_boss_template
SET npc_template_id = 12001,
    attack_cooldown_seconds = 0
WHERE code = 'MINE_ABYSS_TITAN';
