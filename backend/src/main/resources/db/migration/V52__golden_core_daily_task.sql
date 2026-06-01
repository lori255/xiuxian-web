SET @daily_task_realm_required_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'daily_task_template'
      AND COLUMN_NAME = 'realm_required'
);
SET @daily_task_realm_required_sql := IF(@daily_task_realm_required_exists = 0,
    'ALTER TABLE daily_task_template ADD COLUMN realm_required VARCHAR(32) NOT NULL DEFAULT ''QI_REFINING'' AFTER target_count',
    'SELECT 1'
);
PREPARE daily_task_realm_required_stmt FROM @daily_task_realm_required_sql;
EXECUTE daily_task_realm_required_stmt;
DEALLOCATE PREPARE daily_task_realm_required_stmt;

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, reward_json, enabled)
VALUES
    (5010, 'DAILY_CORE_LIGHT_PRACTICE', '完成两次金丹照影修行', 'EXPLORE', 2, 'GOLDEN_CORE', JSON_OBJECT('exp', 260, 'spiritStone', 68, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);
