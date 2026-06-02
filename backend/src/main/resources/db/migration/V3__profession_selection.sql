SET @player_profession_selected_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player_profession'
      AND COLUMN_NAME = 'selected'
);

SET @player_profession_selected_sql := IF(
    @player_profession_selected_exists = 0,
    'ALTER TABLE player_profession ADD COLUMN selected TINYINT NOT NULL DEFAULT 0 AFTER exp',
    'SELECT 1'
);

PREPARE player_profession_selected_stmt FROM @player_profession_selected_sql;
EXECUTE player_profession_selected_stmt;
DEALLOCATE PREPARE player_profession_selected_stmt;
