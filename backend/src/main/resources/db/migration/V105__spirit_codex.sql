-- 五期 B：图鉴·万物志。
-- 把既有内容（物品/事件链/秘境/地标）与新内容（灵宠）纳入统一收集度，给完成型玩家「清单」。
-- 解锁埋点全部挂在已有事件位（首次获得物品/收服灵宠/事件链完成/秘境首通/地标探明全层），
-- 与成就系统 recordAction 同位置新增一行调用，不另起事件体系。

-- ===== 1. 玩家收集条目（按类型 + ref_code 去重） =====

CREATE TABLE IF NOT EXISTS player_codex_entry (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    codex_type VARCHAR(24) NOT NULL,            -- ITEM/PET/EVENT_CHAIN/SECRET_REALM/MAP_NODE
    ref_code VARCHAR(64) NOT NULL,
    unlocked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_codex_entry (player_id, codex_type, ref_code),
    INDEX idx_player_codex_type (player_id, codex_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 2. 万物志各类总数配置（用于完成度分母；可后台调，也可由服务动态统计） =====
-- 这里用 game_config 存各类「应收集总数」与完成度档位奖励灵石。

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('codex.total.ITEM', '0', '万物志·物品类应收集总数（0=按 item_template 动态统计）', 1),
    ('codex.total.PET', '0', '万物志·灵宠类应收集总数（0=按 pet_template 动态统计）', 1),
    ('codex.total.EVENT_CHAIN', '0', '万物志·事件链类应收集总数（0=动态统计）', 1),
    ('codex.total.SECRET_REALM', '0', '万物志·秘境类应收集总数（0=动态统计）', 1),
    ('codex.total.MAP_NODE', '0', '万物志·地标类应收集总数（0=动态统计）', 1),
    ('codex.milestone.bronze_percent', '30', '万物志完成度铜档百分比', 1),
    ('codex.milestone.silver_percent', '60', '万物志完成度银档百分比', 1),
    ('codex.milestone.gold_percent', '100', '万物志完成度金档百分比', 1),
    ('codex.milestone.bronze_stone', '500', '万物志铜档奖励灵石', 1),
    ('codex.milestone.silver_stone', '1500', '万物志银档奖励灵石', 1),
    ('codex.milestone.gold_stone', '4000', '万物志金档奖励灵石', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
