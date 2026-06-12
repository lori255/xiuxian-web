-- 心魔塔接入真实战斗引擎：逐层敌人改由 npc_template 池 + MonsterThreatScaling 线性缩放，
-- 删除自造的难度比分公式（旧 tower.*_growth_percent 量级写崩，第 1 层难度 380 远超新手玩家分数）。
-- 列名沿用 config_key/config_value（见 V95 教训）。

-- 1) 新增塔逐层缩放 config：层数 → 目标战斗等级 g = clamp(round(per_floor*floor + base), 1, 36)
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('tower.level.per_floor', '1.0', '心魔塔每层提升的目标战斗等级（g=境界序号*9+层数，练气1=1…元婴9=36）', 1),
    ('tower.level.base', '0', '心魔塔层数→战斗等级线性映射的基准偏移', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);

-- 2) 停用旧的比分难度键（已被真实战斗取代；保留行但禁用，避免误用）
UPDATE game_config
SET enabled = 0,
    description = CONCAT(description, '（V97 废弃：心魔塔已改用真实战斗引擎，本键不再生效）')
WHERE config_key IN ('tower.hp_growth_percent', 'tower.attack_growth_percent', 'tower.defense_growth_percent')
  AND enabled = 1;
