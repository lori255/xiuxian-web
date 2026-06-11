-- 阶段 4.2：奖励记录结构化明细表
--
-- reward_record.reward_json 继续保留，RecordsService 仍读取旧 JSON。
-- 本表先由 RewardGrantExecutor 双写，用于后续结构化查询和审计。

CREATE TABLE reward_record_target (
    id BIGINT PRIMARY KEY,
    reward_record_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_id BIGINT NULL,
    target_code VARCHAR(128) NOT NULL,
    quantity INT NOT NULL,
    bind_type VARCHAR(32) NULL,
    source_rule_id BIGINT NULL,
    source_rule_item_id BIGINT NULL,
    source_drop_mode VARCHAR(32) NULL,
    drop_owner_type VARCHAR(32) NULL,
    drop_owner_id BIGINT NULL,
    drop_owner_code VARCHAR(128) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_reward_record_target_record (reward_record_id),
    KEY idx_reward_record_target_player_time (player_id, created_at),
    KEY idx_reward_record_target_target (target_type, target_code),
    KEY idx_reward_record_target_rule (source_rule_id, source_rule_item_id),
    CONSTRAINT fk_reward_record_target_record FOREIGN KEY (reward_record_id) REFERENCES reward_record(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
