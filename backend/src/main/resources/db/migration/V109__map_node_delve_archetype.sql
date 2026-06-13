-- 探幽产出原型:节点级覆盖列。为空表示按 node_type → 原型 默认映射解析。
ALTER TABLE map_node
    ADD COLUMN archetype_code VARCHAR(32) NULL
    COMMENT '探幽产出原型: STEADY/JACKPOT/SET_COLLECT/MILESTONE/DYNAMIC; 空=按node_type默认';

CREATE INDEX idx_map_node_archetype ON map_node(archetype_code);
