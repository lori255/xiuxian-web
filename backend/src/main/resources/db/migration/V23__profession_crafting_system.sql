CREATE TABLE IF NOT EXISTS profession_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_profession (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    profession_code VARCHAR(64) NOT NULL,
    level INT NOT NULL DEFAULT 1,
    exp BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_profession (player_id, profession_code),
    INDEX idx_player_profession_player (player_id),
    CONSTRAINT fk_player_profession_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recipe_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    profession_code VARCHAR(64) NOT NULL,
    name VARCHAR(64) NOT NULL,
    min_level INT NOT NULL DEFAULT 1,
    input_json JSON NOT NULL,
    output_json JSON NOT NULL,
    usage_tags_json JSON NOT NULL,
    success_rate_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_recipe_profession (profession_code, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS craft_session (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    recipe_code VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'SUCCESS',
    input_snapshot_json JSON NOT NULL,
    result_json JSON NOT NULL,
    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at DATETIME NULL,
    INDEX idx_craft_session_player (player_id, finished_at),
    CONSTRAINT fk_craft_session_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO profession_template (id, code, name, description, enabled)
VALUES
    (12001, 'ALCHEMY', '炼丹', '以灵草、灵露和妖兽材料炼制修炼、探索与战斗补给。', 1),
    (12002, 'ARTIFACT', '炼器', '以矿石和战斗掉落修补、强化或打造装备。', 1),
    (12003, 'TALISMAN', '制符', '以符纸、灵墨和残页制作探索与战斗一次性符箓。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO recipe_template (id, code, profession_code, name, min_level, input_json, output_json, usage_tags_json, success_rate_json, enabled)
VALUES
    (12101, 'LOW_HEAL_PILL_RECIPE', 'ALCHEMY', '炼制小还丹', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_HEAL_PILL', 'quantity', 1)), 'professionExp', 12),
        JSON_ARRAY('探索补给', '战斗恢复', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12102, 'LOW_QI_PILL_RECIPE', 'ALCHEMY', '炼制凝气丹', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 3)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1)), 'professionExp', 16),
        JSON_ARRAY('战斗补给', '突破准备', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12103, 'BONE_TEMPERING_POWDER_RECIPE', 'ALCHEMY', '炼制淬骨散', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'WOLF_FANG', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'BONE_TEMPERING_POWDER', 'quantity', 1)), 'professionExp', 18),
        JSON_ARRAY('战斗掉落', '体魄温养', '坊市流通'),
        JSON_OBJECT('base', 100),
        1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_level = VALUES(min_level),
    input_json = VALUES(input_json),
    output_json = VALUES(output_json),
    usage_tags_json = VALUES(usage_tags_json),
    success_rate_json = VALUES(success_rate_json),
    enabled = VALUES(enabled);
