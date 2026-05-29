SET @player_role_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player'
      AND COLUMN_NAME = 'role'
);
SET @player_role_sql := IF(@player_role_exists = 0,
    'ALTER TABLE player ADD COLUMN role VARCHAR(24) NOT NULL DEFAULT ''PLAYER'' AFTER password_hash',
    'SELECT 1'
);
PREPARE player_role_stmt FROM @player_role_sql;
EXECUTE player_role_stmt;
DEALLOCATE PREPARE player_role_stmt;

UPDATE player
SET role = 'PLAYER'
WHERE role IS NULL OR role = '';
