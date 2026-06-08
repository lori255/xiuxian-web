-- 补齐缺失索引（幂等版：索引已存在则跳过，避免 Duplicate key name 失败）
-- MySQL 不支持 CREATE INDEX IF NOT EXISTS，用 information_schema 判断后动态执行

-- battle_record.defender_id：按防守方查询战斗记录（被攻击/被掠夺历史）
SET @exist := (SELECT COUNT(*) FROM information_schema.statistics
               WHERE table_schema = DATABASE()
                 AND table_name = 'battle_record'
                 AND index_name = 'idx_battle_record_defender');
SET @sql := IF(@exist = 0,
               'CREATE INDEX idx_battle_record_defender ON battle_record(defender_id, created_at DESC)',
               'DO 0');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- player_item.item_template_id：按物品模板反查持有者
SET @exist := (SELECT COUNT(*) FROM information_schema.statistics
               WHERE table_schema = DATABASE()
                 AND table_name = 'player_item'
                 AND index_name = 'idx_player_item_template');
SET @sql := IF(@exist = 0,
               'CREATE INDEX idx_player_item_template ON player_item(item_template_id)',
               'DO 0');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
