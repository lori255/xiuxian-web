-- V30 数值平衡可调参（配合同批代码改动）：
--   1) 上调战力/装备评分中的灵力权重，让「补灵力」护符不再战力贡献≈0。
--   2) 小境界（境界内 1→9 层）给少量属性，避免境界内成长完全依赖装备；调为 0 即恢复旧行为。
-- 装备词缀改为按稀有度判定（去掉 score>=60 硬断崖）为纯代码改动，无需配置。
-- 全部为新增配置键，读取处均带兜底默认值，配置缺失不影响运行。

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('combat.power.mp_weight', '0.6', '战力评分中灵力上限的权重（原硬编码 0.2）', 1),
    ('equipment.score.mp_weight', '4', '装备评分中灵力加成的权重（原硬编码 2，影响词缀/卖价/自动换装比较）', 1),
    ('progression.minor_breakthrough.hp_gain', '5', '小境界突破获得的气血上限', 1),
    ('progression.minor_breakthrough.mp_gain', '4', '小境界突破获得的灵力上限', 1),
    ('progression.minor_breakthrough.attack_gain', '1', '小境界突破获得的攻击', 1),
    ('progression.minor_breakthrough.defense_gain', '1', '小境界突破获得的防御', 1)
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
