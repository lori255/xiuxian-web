-- V31 存量玩家基础属性重算（配合 V30 引入的小境界属性成长）。
-- 背景：玩家 player 表的 max_hp/max_mp/attack/defense 是「纯境界进度」产物
--   （创建=120/80/18/8，跨大境界 +40/+30/+8/+5；装备/功法/灵根均在运行时 effectiveStats 叠加，不入库）。
--   V30 起小境界(1→9 层)也加属性，存量玩家此前按旧规则成长会落后于新曲线，这里统一按新公式重算。
-- 公式（须与 V30 配置默认值及 CultivationService.advanceRealm 常量保持一致）：
--   r = 境界序号(QI=0/FOUNDATION=1/GOLDEN_CORE=2/NASCHANT_SOUL=3)
--   minorSteps = r*8 + (realm_level-1)
--   max_hp  = 120 + r*40 + minorSteps*5
--   max_mp  =  80 + r*30 + minorSteps*4
--   attack  =  18 + r*8  + minorSteps*1
--   defense =   8 + r*5  + minorSteps*1
-- 重算只会抬高(或持平)存量玩家属性，不会降低；hp/mp 钳制到新上限以内。

UPDATE player p
JOIN (
    SELECT id,
        CASE realm
            WHEN 'QI_REFINING'  THEN 0
            WHEN 'FOUNDATION'   THEN 1
            WHEN 'GOLDEN_CORE'  THEN 2
            WHEN 'NASCHANT_SOUL' THEN 3
            ELSE 0
        END AS r,
        (GREATEST(1, realm_level) - 1) AS lm1
    FROM player
) c ON c.id = p.id
SET
    p.max_hp  = 120 + c.r * 40 + (c.r * 8 + c.lm1) * 5,
    p.max_mp  =  80 + c.r * 30 + (c.r * 8 + c.lm1) * 4,
    p.attack  =  18 + c.r * 8  + (c.r * 8 + c.lm1) * 1,
    p.defense =   8 + c.r * 5  + (c.r * 8 + c.lm1) * 1,
    p.hp = LEAST(p.hp, 120 + c.r * 40 + (c.r * 8 + c.lm1) * 5),
    p.mp = LEAST(p.mp,  80 + c.r * 30 + (c.r * 8 + c.lm1) * 4)
WHERE p.deleted = 0;
