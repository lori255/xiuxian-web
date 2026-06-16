-- 提升探幽获取功法玉简的频率：玉简由探幽「搜寻(SEARCH)」事件产出，此前 SEARCH 与其它行动事件同权重(10)，
-- 在「签名事件 + ~7 个行动事件」的事件池里仅占约 11%，再叠加 50% 复杂事件触发率 → 每深入一层约 5% 才出搜寻，
-- 集齐一个境界的功法很肝。给 SEARCH 单独配更高权重(30,约 3 倍)，把搜寻占比提到约 28%，明显提升出功法频率，
-- 且不抬高其它行动事件/全局复杂事件触发率。运营可热调（INSERT IGNORE 不覆盖线上已调值）。
INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('world.delve.search_event_weight', '30', '探幽搜寻(功法玉简)事件权重(默认高于通用行动事件,提升出功法频率)', 1);
