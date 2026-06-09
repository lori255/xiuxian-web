-- V62 功法与灵根数值平衡：
-- 1. 被动功法升级成长从“每级追加一份基础值”改为温和成长。
-- 2. 给缺少修炼效率被动的元素补低幅 CULTIVATION_RATE，避免路线断档。

UPDATE skill_effect
SET value_per_level = CASE
    WHEN stat_key IN ('CULTIVATION_RATE', 'BREAKTHROUGH_RATE', 'EXPLORE_RISK') THEN FLOOR(base_value * 0.15)
    WHEN stat_key IN ('ATTACK', 'DEFENSE') THEN CASE WHEN base_value <= 1 THEN 0 ELSE GREATEST(1, ROUND(base_value * 0.25)) END
    ELSE GREATEST(1, ROUND(base_value * 0.20))
END
WHERE scope = 'PASSIVE'
  AND effect_type = 'STAT_BONUS'
  AND enabled = 1;

INSERT INTO skill_effect (
    id, skill_id, scope, trigger_timing, target, effect_type, stat_key,
    base_value, value_per_level, percent_value, percent_per_level,
    duration_rounds, duration_per_level, chance_percent, max_stacks, priority, description, enabled
)
SELECT
    6200000000000000000 + seed.seq AS id,
    s.id,
    'PASSIVE',
    'ON_EQUIP',
    'SELF',
    'STAT_BONUS',
    'CULTIVATION_RATE',
    seed.value,
    FLOOR(seed.value * 0.15),
    0,
    0,
    0,
    0,
    100,
    1,
    50,
    '元素被动补充修炼效率',
    1
FROM (
    SELECT 1 AS seq, 'QI_METAL_BONE' AS code, 1 AS value UNION ALL
    SELECT 2, 'FD_METAL_BODY', 2 UNION ALL
    SELECT 3, 'GC_METAL_SEAL', 3 UNION ALL
    SELECT 4, 'NS_METAL_SOUL_SEAL', 4 UNION ALL
    SELECT 5, 'QI_WATER_MIND', 2 UNION ALL
    SELECT 6, 'FD_WATER_SOUL', 3 UNION ALL
    SELECT 7, 'GC_WATER_MIRROR', 4 UNION ALL
    SELECT 8, 'NS_WATER_SOUL_MIRROR', 5 UNION ALL
    SELECT 9, 'QI_FIRE_HEART', 1 UNION ALL
    SELECT 10, 'FD_FIRE_CORE', 2 UNION ALL
    SELECT 11, 'GC_FIRE_SUN', 3 UNION ALL
    SELECT 12, 'NS_FIRE_SOUL_CORE', 4 UNION ALL
    SELECT 13, 'QI_EARTH_BODY', 1 UNION ALL
    SELECT 14, 'FD_EARTH_MERIDIAN', 2 UNION ALL
    SELECT 15, 'GC_EARTH_MOUNTAIN', 3 UNION ALL
    SELECT 16, 'NS_EARTH_SOUL_BODY', 4 UNION ALL
    SELECT 17, 'QI_THUNDER_NERVE', 1 UNION ALL
    SELECT 18, 'FD_THUNDER_PULSE', 2 UNION ALL
    SELECT 19, 'GC_THUNDER_CORE', 3 UNION ALL
    SELECT 20, 'NS_THUNDER_SOUL', 4 UNION ALL
    SELECT 21, 'QI_ICE_MIND', 1 UNION ALL
    SELECT 22, 'FD_ICE_HEART', 2 UNION ALL
    SELECT 23, 'GC_ICE_SOUL', 3 UNION ALL
    SELECT 24, 'NS_ICE_SOUL_HEART', 4
) seed
JOIN skill s ON s.code = seed.code
LEFT JOIN skill_effect existing_effect ON existing_effect.skill_id = s.id
    AND existing_effect.scope = 'PASSIVE'
    AND existing_effect.effect_type = 'STAT_BONUS'
    AND existing_effect.stat_key = 'CULTIVATION_RATE'
WHERE existing_effect.id IS NULL
ON DUPLICATE KEY UPDATE
    base_value = VALUES(base_value),
    value_per_level = VALUES(value_per_level),
    enabled = VALUES(enabled),
    description = VALUES(description);
