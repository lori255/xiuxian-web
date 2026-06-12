-- 为 config_version 添加 (config_type, config_code, version_number) 唯一约束，
-- 防止并发发布/回滚时 MAX(version_number)+1 撞号产生重复版本。
-- 沿用 information_schema 兼容写法，幂等（MySQL 不支持 ADD INDEX IF NOT EXISTS）。
SET @uk_config_version_exists = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'config_version'
      AND INDEX_NAME = 'uk_config_version'
);
SET @uk_config_version_ddl = IF(
    @uk_config_version_exists = 0,
    'ALTER TABLE config_version ADD UNIQUE KEY uk_config_version (config_type, config_code, version_number)',
    'SELECT 1'
);
PREPARE uk_config_version_stmt FROM @uk_config_version_ddl;
EXECUTE uk_config_version_stmt;
DEALLOCATE PREPARE uk_config_version_stmt;
