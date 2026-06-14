-- 按 node_type 回填探幽产出原型(与 game_config.node_type_map 一致);archetype_code 为空者才回填,保留 GM 手工覆盖。
UPDATE map_node SET archetype_code =
    CASE
        WHEN node_type IN ('HERB_FIELD','FIELD','MARSH','MINE','ICE_FIELD') THEN 'STEADY'
        WHEN node_type IN ('FOREST','BEAST_DEN','WASTELAND','VOLCANO','THUNDER','ABYSS','REEF') THEN 'JACKPOT'
        WHEN node_type IN ('RUINS','NECROPOLIS','STAR_SEA','VOID_RIFT') THEN 'SET_COLLECT'
        WHEN node_type IN ('SKY_CITY') THEN 'MILESTONE'
        ELSE archetype_code
    END
WHERE enabled = 1 AND (archetype_code IS NULL OR archetype_code = '');

-- DYNAMIC 给可探幽的渡口类变体,按需单点指定(示例:清溪渡口)。
UPDATE map_node SET archetype_code = 'DYNAMIC'
WHERE code = 'QINGXI_FERRY_NODE' AND enabled = 1;
