-- 添加节点能力位标记字段，用于配置驱动替代硬编码判断逻辑
-- 位标记定义：
--   位 0 (值 1): 可破阵 (can_break_array)
--   位 1 (值 2): 可进入 (is_enterable)
--   位 2 (值 4): 秘境节点 (is_secret)
--
-- 示例：
--   capabilities = 7 (111): 可破阵 + 可进入 + 秘境
--   capabilities = 2 (010): 仅可进入
--   capabilities = 0 (000): 无特殊能力

ALTER TABLE map_node
    ADD COLUMN capabilities INT NOT NULL DEFAULT 0
    COMMENT '节点能力位标记: 1=可破阵, 2=可进入, 4=秘境';

-- 根据现有 node_type 设置能力值
UPDATE map_node SET capabilities =
    CASE
        -- 秘境节点：可破阵(1) + 可进入(2) + 秘境(4) = 7
        WHEN node_type IN ('HERB_FIELD', 'MINE', 'RUINS', 'CAVE', 'VOID_RIFT', 'ABYSS', 'NECROPOLIS')
            THEN 7

        -- 可进入的非秘境节点：可进入(2) = 2
        WHEN node_type IN ('MARKET', 'FERRY', 'PORT', 'SECT', 'SKY_CITY')
            THEN 2

        -- 其他节点：无特殊能力
        ELSE 0
    END
WHERE enabled = 1;

-- 添加索引以支持按能力查询
CREATE INDEX idx_map_node_capabilities ON map_node(capabilities);
