CREATE TABLE IF NOT EXISTS path_template (
    code VARCHAR(32) PRIMARY KEY,
    name VARCHAR(32) NOT NULL,
    description VARCHAR(255) NOT NULL,
    bonus_json JSON NOT NULL,
    exploration_bonus_json JSON NOT NULL,
    combat_style_json JSON NOT NULL,
    unlock_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_path_template_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_path (
    player_id BIGINT PRIMARY KEY,
    path_code VARCHAR(32) NOT NULL,
    level INT NOT NULL DEFAULT 1,
    exp BIGINT NOT NULL DEFAULT 0,
    selected_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_player_path_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_path_template FOREIGN KEY (path_code) REFERENCES path_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO path_template (code, name, description, bonus_json, exploration_bonus_json, combat_style_json, unlock_json, enabled)
VALUES
    ('SWORD', '剑修', '以剑意和爆发压制对手，适合挑战强敌和处理遗迹残影。', JSON_OBJECT('attackPercent', 6), JSON_OBJECT('tags', JSON_ARRAY('遗迹', '剑痕')), JSON_OBJECT('style', '爆发', 'recommendedSkillPaths', JSON_ARRAY('COMBAT')), JSON_OBJECT('realm', 'QI_REFINING', 'realmLevel', 3), 1),
    ('BODY', '体修', '以气血和筋骨承受风险，适合高危地块、秘境容错和持久战。', JSON_OBJECT('hpPercent', 8, 'defensePercent', 4), JSON_OBJECT('tags', JSON_ARRAY('高风险', '荒原')), JSON_OBJECT('style', '承伤', 'recommendedSkillPaths', JSON_ARRAY('BODY', 'DEFENSE')), JSON_OBJECT('realm', 'QI_REFINING', 'realmLevel', 3), 1),
    ('ALCHEMY', '丹修', '擅长辨药、控丹毒和补给循环，适合灵草、毒瘴和坊市供给。', JSON_OBJECT('mpPercent', 4), JSON_OBJECT('tags', JSON_ARRAY('灵草', '丹药')), JSON_OBJECT('style', '续航', 'recommendedSkillPaths', JSON_ARRAY('HEAL', 'TUNA')), JSON_OBJECT('realm', 'QI_REFINING', 'realmLevel', 3), 1),
    ('SPELL', '法修', '重视灵力调度和五行术法，适合阵法、元素地形和控制战斗。', JSON_OBJECT('mpPercent', 8), JSON_OBJECT('tags', JSON_ARRAY('阵法', '五行')), JSON_OBJECT('style', '控场', 'recommendedSkillPaths', JSON_ARRAY('COMBAT', 'CONTROL', 'DEFENSE')), JSON_OBJECT('realm', 'QI_REFINING', 'realmLevel', 3), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    bonus_json = VALUES(bonus_json),
    exploration_bonus_json = VALUES(exploration_bonus_json),
    combat_style_json = VALUES(combat_style_json),
    unlock_json = VALUES(unlock_json),
    enabled = VALUES(enabled);
