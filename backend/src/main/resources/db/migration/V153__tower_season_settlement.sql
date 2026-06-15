-- 后期内容大扩展 · 飞升顶点可持续循环（主路线图 §13.4 选项A，DoD"不可省"）：
-- 无尽塔周排名结算发奖 —— 给满级/飞升玩家一个可重复、有产出的循环目标。
-- 塔已无限层 + 飞升玩家(g>36)经过顶成长有挑战；本期补"周结算发奖"这一缺口。

-- 结算账本：每 week_key 只结算一次（幂等防重发，定时器重触发/应用重启安全）。
CREATE TABLE IF NOT EXISTS tower_season_settlement (
    id BIGINT PRIMARY KEY,
    week_key VARCHAR(16) NOT NULL COMMENT '已结算的周标识（如 2026-W24）',
    settled_count INT NOT NULL DEFAULT 0 COMMENT '本次发奖玩家数',
    settled_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tower_settlement_week (week_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='试炼塔周排名结算账本（幂等键）';

-- 排名奖励配置（名次 → 灵石；可运营热调）。结算时第 rank 名发 reward_base × tier_multiplier[rank]。
INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('tower.ranking.settlement_enabled', '1', '试炼塔周排名结算开关', 1),
  ('tower.ranking.reward_base_stone', '2000', '试炼塔周排名奖励灵石基数', 1),
  ('tower.ranking.reward_top_n', '10', '试炼塔周排名发奖名额', 1),
  -- 名次倍率(逗号分隔,第1..第N名)，第1名×5 递减到第10名×1
  ('tower.ranking.tier_multipliers', '5.0,4.0,3.2,2.6,2.2,1.8,1.5,1.3,1.15,1.0', '试炼塔周排名各名次奖励倍率', 1),
  -- 飞升专属高难塔段：飞升玩家(战斗等级90)推荐挑战的塔层起点，仅文档/前端提示用
  ('tower.ascension_tier.recommended_floor', '90', '飞升修士推荐挑战的试炼塔层（顶点循环高难档起点）', 1);
