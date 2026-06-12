-- 控制技能平衡：
-- 1. 控制技能改为高灵力消耗和较长冷却，避免双控制低成本轮换。
-- 2. 火系控制偏封禁，雷系控制偏眩晕，风系控制偏定身。
-- 3. 具体控制时长仍由 skill_effect.duration_rounds 决定，战斗引擎只做连控衰减。

UPDATE skill s
JOIN (
    SELECT 'QI_FIRE_SMOKE' AS code, 24 AS mp_cost, 3 AS cooldown, 'SILENCE' AS control_key UNION ALL
    SELECT 'QI_THUNDER_FLASH', 30, 3, 'STUN' UNION ALL
    SELECT 'QI_WIND_SNARE', 26, 3, 'ROOT' UNION ALL
    SELECT 'FD_FIRE_BLIND', 44, 3, 'SILENCE' UNION ALL
    SELECT 'FD_THUNDER_STUN', 50, 4, 'STUN' UNION ALL
    SELECT 'FD_WIND_BIND', 42, 3, 'ROOT' UNION ALL
    SELECT 'GC_FIRE_PRISON', 72, 4, 'SILENCE' UNION ALL
    SELECT 'GC_THUNDER_CHAIN', 82, 4, 'STUN' UNION ALL
    SELECT 'GC_WIND_CAGE', 70, 4, 'ROOT' UNION ALL
    SELECT 'NS_FIRE_SOUL_PRISON', 112, 4, 'SILENCE' UNION ALL
    SELECT 'NS_THUNDER_CAGE', 126, 5, 'STUN' UNION ALL
    SELECT 'NS_WIND_VOID_BIND', 108, 4, 'ROOT'
) balance ON balance.code = s.code
SET
    s.mp_cost = balance.mp_cost,
    s.cooldown = balance.cooldown,
    s.description = CASE balance.control_key
        WHEN 'SILENCE' THEN CONCAT(s.name, '以灵压封禁敌方术法，控制稳定但灵力消耗高。')
        WHEN 'ROOT' THEN CONCAT(s.name, '牵制敌方身法并削弱出手，控制稳定但灵力消耗高。')
        ELSE CONCAT(s.name, '以强压眩晕敌方行动，控制稳定但灵力消耗高。')
    END;

UPDATE skill_effect se
JOIN skill s ON s.id = se.skill_id
JOIN (
    SELECT 'QI_FIRE_SMOKE' AS code, 24 AS mp_cost, 3 AS cooldown, 'SILENCE' AS control_key UNION ALL
    SELECT 'QI_THUNDER_FLASH', 30, 3, 'STUN' UNION ALL
    SELECT 'QI_WIND_SNARE', 26, 3, 'ROOT' UNION ALL
    SELECT 'FD_FIRE_BLIND', 44, 3, 'SILENCE' UNION ALL
    SELECT 'FD_THUNDER_STUN', 50, 4, 'STUN' UNION ALL
    SELECT 'FD_WIND_BIND', 42, 3, 'ROOT' UNION ALL
    SELECT 'GC_FIRE_PRISON', 72, 4, 'SILENCE' UNION ALL
    SELECT 'GC_THUNDER_CHAIN', 82, 4, 'STUN' UNION ALL
    SELECT 'GC_WIND_CAGE', 70, 4, 'ROOT' UNION ALL
    SELECT 'NS_FIRE_SOUL_PRISON', 112, 4, 'SILENCE' UNION ALL
    SELECT 'NS_THUNDER_CAGE', 126, 5, 'STUN' UNION ALL
    SELECT 'NS_WIND_VOID_BIND', 108, 4, 'ROOT'
) balance ON balance.code = s.code
SET
    se.stat_key = balance.control_key,
    se.chance_percent = 100,
    se.description = CASE balance.control_key
        WHEN 'SILENCE' THEN '控制技能附加封禁'
        WHEN 'ROOT' THEN '控制技能附加定身'
        ELSE '控制技能附加眩晕'
    END
WHERE se.scope = 'ACTIVE'
  AND se.effect_type = 'CONTROL'
  AND se.enabled = 1;
