-- 硬编码②（批2·试炼塔首通 + 修为速率）：把写死的塔首通灵石公式与修为系数迁进 game_config。
-- 代码侧保留同值默认，未配置环境/单测行为不变。
-- 注：探幽各 archetype 的逐层奖励曲线常数留待后续单独一批。

INSERT INTO game_config (config_key, config_value, description, enabled) VALUES
    -- 试炼塔首通灵石 = base + per_floor * 层（扫荡按半数累加）
    ('tower.first_clear.base_stones',      '15', '试炼塔首通灵石基数', 1),
    ('tower.first_clear.per_floor_stones', '5',  '试炼塔首通灵石每层增量', 1),
    -- 修为速率公式系数（baseRatePerHour）
    ('cultivation.base_rate_per_hour',      '240',  '修为基础速率(每时辰基数)', 1),
    ('cultivation.realm_rate_per_order',    '0.65', '修为速率：每境界序号加成', 1),
    ('cultivation.level_rate_per_sublevel', '0.08', '修为速率：每子层级加成', 1),
    ('cultivation.full_mp_buff_rate',       '1.05', '灵力充盈(>=80%)修为速率加成', 1),
    -- 突破灵石需求 = base * 层 * (境界序号+1)
    ('cultivation.breakthrough_stone_base', '50', '突破灵石需求基数', 1)
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
