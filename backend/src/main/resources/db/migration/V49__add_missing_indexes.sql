-- 为 battle_record 添加 defender_id 索引
CREATE INDEX IF NOT EXISTS idx_battle_record_defender ON battle_record(defender_id, created_at DESC);

-- 为 player_item 添加 item_template_id 索引
CREATE INDEX IF NOT EXISTS idx_player_item_template ON player_item(item_template_id);
