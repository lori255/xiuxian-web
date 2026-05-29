ALTER TABLE player_exploration_state
    ADD COLUMN intel_region_id BIGINT NULL AFTER next_available_at,
    ADD COLUMN intel_risk_reduction INT NOT NULL DEFAULT 0 AFTER intel_region_id,
    ADD COLUMN intel_reward_hint VARCHAR(255) NOT NULL DEFAULT '' AFTER intel_risk_reduction,
    ADD COLUMN intel_expires_at DATETIME NULL AFTER intel_reward_hint,
    ADD INDEX idx_explore_state_intel (player_id, intel_region_id, intel_expires_at);
