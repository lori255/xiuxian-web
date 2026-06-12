-- 威胁度驱动怪物等级 + 风险重构：等级随地图威胁度线性提升，属性沿玩家曲线跟随；
-- 风险 = 固定(威胁度) + 玩家境界。列名沿用 config_key/config_value（见 V95 教训）。
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('monster.level.per_danger', '2.3', '每点地图威胁度提升的怪物战斗等级（g=境界序号*9+层数）', 1),
    ('monster.level.base', '0', '怪物战斗等级线性映射的基准偏移', 1),
    ('delve.risk_base', '30', '同战斗等级时的基础探幽风险百分比', 1),
    ('delve.risk_per_level', '3', '怪物与玩家每 1 点战斗等级差带来的风险百分比', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
