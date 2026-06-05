-- 地标探幽（push-your-luck）会话表：承载一次"深入/收手"探险的暂存收获、当前层和风险。
CREATE TABLE IF NOT EXISTS player_node_delve (
    id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    node_id BIGINT NOT NULL,
    current_depth INT NOT NULL DEFAULT 0,
    max_depth INT NOT NULL DEFAULT 3,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    risk_percent INT NOT NULL DEFAULT 0,
    yield_percent INT NOT NULL DEFAULT 100,
    pending_haul_json TEXT NULL,
    state_json TEXT NULL,
    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    expires_at DATETIME NULL,
    PRIMARY KEY (id),
    INDEX idx_player_node_delve_player (player_id, status),
    INDEX idx_player_node_delve_node (node_id),
    CONSTRAINT fk_player_node_delve_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_node_delve_node FOREIGN KEY (node_id) REFERENCES map_node(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
