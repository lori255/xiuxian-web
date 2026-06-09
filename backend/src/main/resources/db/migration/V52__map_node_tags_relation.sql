-- ============================================================
-- JSON 关系化切片 #3：map_node.resource_tags_json / encounter_tags_json
--
-- 背景：两列都是纯字符串数组，用于标记地图节点的资源类型和遭遇类型。
--       WorldMapService 的各种采集/探索/战斗逻辑用这些 tag 做匹配判断。
--
-- 改造策略：每列建一个子表，存 (map_node_id, tag, ordinal)。
--           tag 是自由文本无 FK 约束（游戏策划配置的语义标签）。
--
-- 本迁移：建表 -> 回填 -> 删除 JSON 列
-- ============================================================

-- Step 1: 建 resource_tag 子表
DROP TABLE IF EXISTS map_node_resource_tag;
CREATE TABLE map_node_resource_tag (
    id BIGINT PRIMARY KEY COMMENT '主键',
    map_node_id BIGINT NOT NULL COMMENT '地图节点 ID',
    tag VARCHAR(64) NOT NULL COMMENT '资源标签（如"灵草"、"矿石"）',
    ordinal INT NOT NULL DEFAULT 0 COMMENT '标签在原数组中的顺序',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_map_node_resource_tag_node
        FOREIGN KEY (map_node_id) REFERENCES map_node(id)
        ON DELETE CASCADE,

    INDEX idx_map_node_resource_tag_node (map_node_id),
    INDEX idx_map_node_resource_tag_tag (tag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='地图节点资源标签表（替代 map_node.resource_tags_json）';

-- Step 2: 建 encounter_tag 子表
DROP TABLE IF EXISTS map_node_encounter_tag;
CREATE TABLE map_node_encounter_tag (
    id BIGINT PRIMARY KEY COMMENT '主键',
    map_node_id BIGINT NOT NULL COMMENT '地图节点 ID',
    tag VARCHAR(64) NOT NULL COMMENT '遭遇标签（如"妖兽"、"修士"）',
    ordinal INT NOT NULL DEFAULT 0 COMMENT '标签在原数组中的顺序',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_map_node_encounter_tag_node
        FOREIGN KEY (map_node_id) REFERENCES map_node(id)
        ON DELETE CASCADE,

    INDEX idx_map_node_encounter_tag_node (map_node_id),
    INDEX idx_map_node_encounter_tag_tag (tag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='地图节点遭遇标签表（替代 map_node.encounter_tags_json）';

-- Step 3: 回填 resource_tag（炸开 resource_tags_json 数组）
INSERT INTO map_node_resource_tag (id, map_node_id, tag, ordinal)
SELECT
    5300000000000000000 + ROW_NUMBER() OVER (ORDER BY n.id, jt.ord) AS id,
    n.id AS map_node_id,
    jt.tag,
    jt.ord AS ordinal
FROM map_node n
JOIN JSON_TABLE(
    n.resource_tags_json,
    '$[*]' COLUMNS (
        tag VARCHAR(64) CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci PATH '$',
        ord FOR ORDINALITY
    )
) jt ON TRUE
WHERE JSON_LENGTH(n.resource_tags_json) > 0;

-- Step 4: 回填 encounter_tag（炸开 encounter_tags_json 数组）
INSERT INTO map_node_encounter_tag (id, map_node_id, tag, ordinal)
SELECT
    5400000000000000000 + ROW_NUMBER() OVER (ORDER BY n.id, jt.ord) AS id,
    n.id AS map_node_id,
    jt.tag,
    jt.ord AS ordinal
FROM map_node n
JOIN JSON_TABLE(
    n.encounter_tags_json,
    '$[*]' COLUMNS (
        tag VARCHAR(64) CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci PATH '$',
        ord FOR ORDINALITY
    )
) jt ON TRUE
WHERE JSON_LENGTH(n.encounter_tags_json) > 0;

-- Step 5: 删除冗余 JSON 列
ALTER TABLE map_node DROP COLUMN resource_tags_json;
ALTER TABLE map_node DROP COLUMN encounter_tags_json;
