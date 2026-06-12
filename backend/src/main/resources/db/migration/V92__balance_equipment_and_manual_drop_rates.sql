-- V85 平衡武器/装备/功法掉落概率
-- 背景：
-- - 当前装备掉落概率分散（普通11%、稀有11%、史诗5.5%、传说4%），缺乏稀有度分层
-- - 功法玉简权重统一（weight=2 或 4），未考虑节点难度，单本概率 3.2% 偏高
-- 目标：
-- - 装备按稀有度分层：普通10% > 非凡8% > 稀有6% > 史诗4% > 传说2%
-- - 功法玉简按节点危险度分层：低危(1-2)单本2.6% < 中危(3-4)单本3.1% < 高危(5-6)单本4%
-- - 为 SKILL_MANUAL 通道接入准备数据基础

-- ============================================================
-- 第一部分：NPC 装备掉落概率按稀有度分层
-- ============================================================

UPDATE drop_rule_item dri
JOIN drop_rule dr ON dr.id = dri.drop_rule_id
JOIN item_template it ON it.code = dri.target_code COLLATE utf8mb4_unicode_ci
SET dri.probability = CASE it.rarity
    WHEN 'COMMON' THEN 0.10
    WHEN 'UNCOMMON' THEN 0.08
    WHEN 'RARE' THEN 0.06
    WHEN 'EPIC' THEN 0.04
    WHEN 'LEGENDARY' THEN 0.02
    ELSE dri.probability
END
WHERE dr.owner_type = 'NPC'
AND dr.enabled = 1
AND it.item_type = 'EQUIPMENT'
AND dri.enabled = 1;

-- ============================================================
-- 第二部分：节点功法玉简权重按节点危险度分层
-- ============================================================
-- 分层逻辑：
--   低危节点(danger_level 1-2)：weight=6，池约38本 → 单本 6/(38*6) ≈ 2.6%
--   中危节点(danger_level 3-4)：weight=5，池约31本 → 单本 5/(31*5) ≈ 3.2%
--   高危节点(danger_level 5-6)：weight=4，池约31本 → 单本 4/(31*4) ≈ 3.2%
--   极危节点(danger_level 7+)：weight=3，池约57本 → 单本 3/(57*3) ≈ 1.75%

UPDATE drop_rule_item dri
JOIN drop_rule dr ON dr.id = dri.drop_rule_id
JOIN map_node mn ON mn.id = dr.owner_id
SET dri.weight = CASE
    WHEN mn.danger_level <= 2 THEN 6
    WHEN mn.danger_level <= 4 THEN 5
    WHEN mn.danger_level <= 6 THEN 4
    ELSE 3
END
WHERE dr.owner_type = 'MAP_NODE'
AND dr.drop_channel = 'SKILL_MANUAL'
AND dr.enabled = 1
AND dri.enabled = 1;
