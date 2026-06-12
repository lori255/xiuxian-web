-- 修复地图节点秘境标志：后期节点不应该都进入秘境
-- 
-- 问题：所有后期节点 capabilities = 7 (二进制 111)，包含秘境标志 (bit 4)
-- 导致探幽到核心时全部跳转到"断碑剑境"秘境
--
-- 修复：只保留前4个节点的秘境入口，其他节点去掉秘境标志

UPDATE map_node 
SET capabilities = capabilities & ~4
WHERE (capabilities & 4) > 0 
  AND code NOT IN (
    'SPIRIT_FIELD_NODE',     -- 灵田节点 -> 百草园秘境
    'ANCIENT_RUINS_NODE',    -- 古迹节点 -> 断碑剑境
    'CAVE_ABODE_NODE',       -- 洞府节点 -> 青溪水境
    'BLACKSTONE_MINE_NODE'   -- 黑石矿 -> 矿心秘境
  );
