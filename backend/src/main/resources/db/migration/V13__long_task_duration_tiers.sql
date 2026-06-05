SET @schema_name = DATABASE();

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE player_long_task ADD COLUMN duration_tier VARCHAR(24) NOT NULL DEFAULT ''BASIC'' AFTER slot_type',
        'SET @noop = 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'player_long_task'
      AND COLUMN_NAME = 'duration_tier'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
