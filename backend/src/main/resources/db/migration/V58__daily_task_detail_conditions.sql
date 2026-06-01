SET @daily_task_condition_json_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'daily_task_template'
      AND COLUMN_NAME = 'condition_json'
);
SET @daily_task_condition_json_sql := IF(@daily_task_condition_json_exists = 0,
    'ALTER TABLE daily_task_template ADD COLUMN condition_json JSON NULL AFTER realm_required',
    'SELECT 1'
);
PREPARE daily_task_condition_json_stmt FROM @daily_task_condition_json_sql;
EXECUTE daily_task_condition_json_stmt;
DEALLOCATE PREPARE daily_task_condition_json_stmt;

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5011, 'DAILY_CORE_PATTERN_TRACING', '完成一次丹纹复描', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_TRACING_210M')), JSON_OBJECT('exp', 220, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);
