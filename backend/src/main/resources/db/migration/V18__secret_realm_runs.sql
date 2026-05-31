CREATE TABLE IF NOT EXISTS secret_realm_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    min_realm VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    entrance_tile_rule_json JSON NOT NULL,
    entry_cost_json JSON NOT NULL,
    step_count INT NOT NULL DEFAULT 3,
    drop_table_json JSON NOT NULL,
    first_clear_reward_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_secret_realm_enabled (enabled, min_realm)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_secret_run (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    realm_code VARCHAR(64) NOT NULL,
    tile_id BIGINT NULL,
    current_step INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    rewards_json JSON NOT NULL,
    expires_at DATETIME NOT NULL,
    completed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_secret_run_active (player_id, status, expires_at),
    INDEX idx_player_secret_run_realm (player_id, realm_code, status),
    INDEX idx_player_secret_run_tile (tile_id, status),
    CONSTRAINT fk_secret_run_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_secret_run_template FOREIGN KEY (realm_code) REFERENCES secret_realm_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_tile_rule_json, entry_cost_json, step_count, drop_table_json, first_clear_reward_json, enabled)
VALUES
    (9301, 'HERB_GARDEN_REALM', '灵圃小境', 'QI_REFINING', JSON_OBJECT('specialLocation', 'HERB_FIELD', 'terrain', 'forest'), JSON_OBJECT('spiritStone', 12), 3, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '辨草入径', 'reward', JSON_OBJECT('exp', 35, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)))),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '灵露分流', 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 8)),
        JSON_OBJECT('step', 3, 'type', 'BOSS', 'title', '药圃灵傀', 'reward', JSON_OBJECT('exp', 80, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1))))
    ), JSON_OBJECT('exp', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))), 1),
    (9302, 'RUIN_SWORD_REALM', '断碑剑境', 'QI_REFINING', JSON_OBJECT('specialLocation', 'RUINS', 'terrain', 'ruins'), JSON_OBJECT('spiritStone', 25), 3, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'EVENT', 'title', '听碑辨锋', 'reward', JSON_OBJECT('exp', 55)),
        JSON_OBJECT('step', 2, 'type', 'BATTLE', 'title', '残影试剑', 'reward', JSON_OBJECT('exp', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BOSS', 'title', '断碑剑痕', 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 35))
    ), JSON_OBJECT('exp', 150, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_realm = VALUES(min_realm),
    entrance_tile_rule_json = VALUES(entrance_tile_rule_json),
    entry_cost_json = VALUES(entry_cost_json),
    step_count = VALUES(step_count),
    drop_table_json = VALUES(drop_table_json),
    first_clear_reward_json = VALUES(first_clear_reward_json),
    enabled = VALUES(enabled);
