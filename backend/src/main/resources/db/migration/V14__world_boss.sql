CREATE TABLE IF NOT EXISTS world_boss_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    realm VARCHAR(32) NOT NULL,
    max_hp BIGINT NOT NULL,
    attack INT NOT NULL DEFAULT 0,
    defense INT NOT NULL DEFAULT 0,
    duration_hours INT NOT NULL DEFAULT 72,
    attack_cooldown_seconds INT NOT NULL DEFAULT 60,
    contribution_reward_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_world_boss_template_enabled (enabled, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_boss_spawn (
    id BIGINT PRIMARY KEY,
    boss_code VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    max_hp BIGINT NOT NULL,
    remaining_hp BIGINT NOT NULL,
    started_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    defeated_at DATETIME NULL,
    killer_player_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_world_boss_spawn_active (status, ends_at),
    INDEX idx_world_boss_spawn_boss (boss_code, started_at),
    INDEX idx_world_boss_spawn_killer (killer_player_id),
    CONSTRAINT fk_world_boss_spawn_template FOREIGN KEY (boss_code) REFERENCES world_boss_template(code),
    CONSTRAINT fk_world_boss_spawn_killer FOREIGN KEY (killer_player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_boss_contribution (
    id BIGINT PRIMARY KEY,
    spawn_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    damage BIGINT NOT NULL DEFAULT 0,
    attack_count INT NOT NULL DEFAULT 0,
    last_attack_at DATETIME NULL,
    reward_claimed TINYINT NOT NULL DEFAULT 0,
    claimed_tier VARCHAR(64) NULL,
    reward_claimed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_world_boss_contribution_player (spawn_id, player_id),
    INDEX idx_world_boss_contribution_rank (spawn_id, damage),
    INDEX idx_world_boss_contribution_player (player_id, updated_at),
    CONSTRAINT fk_world_boss_contribution_spawn FOREIGN KEY (spawn_id) REFERENCES world_boss_spawn(id),
    CONSTRAINT fk_world_boss_contribution_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS world_boss_attack_log (
    id BIGINT PRIMARY KEY,
    spawn_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    damage BIGINT NOT NULL,
    boss_remaining_hp BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_world_boss_attack_spawn (spawn_id, created_at),
    INDEX idx_world_boss_attack_player (player_id, created_at),
    CONSTRAINT fk_world_boss_attack_spawn FOREIGN KEY (spawn_id) REFERENCES world_boss_spawn(id),
    CONSTRAINT fk_world_boss_attack_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO world_boss_template (
    id, code, name, realm, max_hp, attack, defense, duration_hours, attack_cooldown_seconds, contribution_reward_json, enabled
) VALUES (
    12001,
    'MINE_ABYSS_TITAN',
    '裂矿渊傀',
    'QI_REFINING',
    180000,
    52,
    18,
    72,
    60,
    JSON_ARRAY(
        JSON_OBJECT('code', 'PARTICIPATE', 'label', '参与', 'minDamage', 1, 'reward', JSON_OBJECT('exp', 80, 'spiritStone', 20, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)))),
        JSON_OBJECT('code', 'ASSIST', 'label', '协战', 'minPercent', 0.5, 'reward', JSON_OBJECT('exp', 160, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
        JSON_OBJECT('code', 'MAIN_FORCE', 'label', '主力', 'minPercent', 2, 'reward', JSON_OBJECT('exp', 310, 'spiritStone', 88, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
        JSON_OBJECT('code', 'HEAVY_HIT', 'label', '重创', 'minPercent', 5, 'reward', JSON_OBJECT('exp', 620, 'spiritStone', 180, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 3)))),
        JSON_OBJECT('code', 'VANQUISH', 'label', '斩魔', 'minPercent', 10, 'reward', JSON_OBJECT('exp', 980, 'spiritStone', 320, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2))))
    ),
    1
) ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    realm = VALUES(realm),
    max_hp = VALUES(max_hp),
    attack = VALUES(attack),
    defense = VALUES(defense),
    duration_hours = VALUES(duration_hours),
    attack_cooldown_seconds = VALUES(attack_cooldown_seconds),
    contribution_reward_json = VALUES(contribution_reward_json),
    enabled = VALUES(enabled);
