SET @explore_intel_region_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player_exploration_state'
      AND COLUMN_NAME = 'intel_region_id'
);
SET @explore_intel_region_sql := IF(@explore_intel_region_exists = 0,
    'ALTER TABLE player_exploration_state ADD COLUMN intel_region_id BIGINT NULL AFTER next_available_at',
    'SELECT 1'
);
PREPARE explore_intel_region_stmt FROM @explore_intel_region_sql;
EXECUTE explore_intel_region_stmt;
DEALLOCATE PREPARE explore_intel_region_stmt;

SET @explore_intel_risk_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player_exploration_state'
      AND COLUMN_NAME = 'intel_risk_reduction'
);
SET @explore_intel_risk_sql := IF(@explore_intel_risk_exists = 0,
    'ALTER TABLE player_exploration_state ADD COLUMN intel_risk_reduction INT NOT NULL DEFAULT 0 AFTER intel_region_id',
    'SELECT 1'
);
PREPARE explore_intel_risk_stmt FROM @explore_intel_risk_sql;
EXECUTE explore_intel_risk_stmt;
DEALLOCATE PREPARE explore_intel_risk_stmt;

SET @explore_intel_hint_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player_exploration_state'
      AND COLUMN_NAME = 'intel_reward_hint'
);
SET @explore_intel_hint_sql := IF(@explore_intel_hint_exists = 0,
    'ALTER TABLE player_exploration_state ADD COLUMN intel_reward_hint VARCHAR(255) NOT NULL DEFAULT '''' AFTER intel_risk_reduction',
    'SELECT 1'
);
PREPARE explore_intel_hint_stmt FROM @explore_intel_hint_sql;
EXECUTE explore_intel_hint_stmt;
DEALLOCATE PREPARE explore_intel_hint_stmt;

SET @explore_intel_expires_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player_exploration_state'
      AND COLUMN_NAME = 'intel_expires_at'
);
SET @explore_intel_expires_sql := IF(@explore_intel_expires_exists = 0,
    'ALTER TABLE player_exploration_state ADD COLUMN intel_expires_at DATETIME NULL AFTER intel_reward_hint',
    'SELECT 1'
);
PREPARE explore_intel_expires_stmt FROM @explore_intel_expires_sql;
EXECUTE explore_intel_expires_stmt;
DEALLOCATE PREPARE explore_intel_expires_stmt;

SET @explore_intel_index_exists := (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player_exploration_state'
      AND INDEX_NAME = 'idx_explore_state_intel'
);
SET @explore_intel_index_sql := IF(@explore_intel_index_exists = 0,
    'ALTER TABLE player_exploration_state ADD INDEX idx_explore_state_intel (player_id, intel_region_id, intel_expires_at)',
    'SELECT 1'
);
PREPARE explore_intel_index_stmt FROM @explore_intel_index_sql;
EXECUTE explore_intel_index_stmt;
DEALLOCATE PREPARE explore_intel_index_stmt;
