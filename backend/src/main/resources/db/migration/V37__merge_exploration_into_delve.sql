-- 将"探索事件"彻底融入"探幽"：复杂事件表 + 会话挂起字段 + 数据迁移 + 退役旧探索表。
-- 设计：探幽逐层 deepen 时按概率触发一条 delve_event_template（带选项的复杂事件），
-- 会话挂起等待玩家选择；选择后奖励并入探幽暂存收获（延迟结算），失败按 setback 折损。

-- 1) 复杂事件模板表（挂在 node 维度，按层级 depth_band 触发）
CREATE TABLE IF NOT EXISTS delve_event_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    node_id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    event_type VARCHAR(32) NOT NULL,
    description VARCHAR(255) NOT NULL,
    choices_json JSON NOT NULL,
    depth_band VARCHAR(16) NOT NULL DEFAULT 'ANY',
    weight INT NOT NULL DEFAULT 10,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_delve_event_node (node_id, depth_band, enabled),
    CONSTRAINT fk_delve_event_node FOREIGN KEY (node_id) REFERENCES map_node(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2) 探幽会话表新增"待决策事件"字段
ALTER TABLE player_node_delve
    ADD COLUMN pending_event_id BIGINT NULL AFTER state_json,
    ADD COLUMN pending_event_choices_json TEXT NULL AFTER pending_event_id;

-- 3) 数据迁移：旧探索事件 -> 复杂事件，按 region 选一个主探幽节点（排除坊市/照影台派生节点）
INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled)
SELECT
    e.id + 100000 AS id,
    e.code,
    n.node_id,
    e.name,
    e.event_type,
    e.description,
    e.choices_json,
    CASE e.event_type
        WHEN 'REST'     THEN 'EARLY'
        WHEN 'GATHER'   THEN 'ANY'
        WHEN 'MERCHANT' THEN 'ANY'
        WHEN 'CHANCE'   THEN 'MID'
        WHEN 'RISK'     THEN 'DEEP'
        WHEN 'TRAP'     THEN 'DEEP'
        WHEN 'HIDDEN'   THEN 'DEEP'
        ELSE 'ANY'
    END AS depth_band,
    e.weight,
    e.enabled
FROM exploration_event_template e
JOIN (
    SELECT region_id, MIN(id) AS node_id
    FROM map_node
    WHERE enabled = 1
      AND code NOT LIKE '%MARKET%'
      AND code NOT LIKE '%DAIS%'
    GROUP BY region_id
) n ON n.region_id = e.region_id
WHERE e.enabled = 1
ON DUPLICATE KEY UPDATE
    node_id = VALUES(node_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    depth_band = VALUES(depth_band),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

-- 4) 破障丹事件（壁上残诀）保持稀有：放到 DEEP 层、降低权重
UPDATE delve_event_template
SET depth_band = 'DEEP', weight = 4
WHERE code = 'CAVE_WALL_MANTRA';

-- 4.1) 修正破障丹来源描述，与实际获取路径（临时洞府探幽深层奇遇）一致
UPDATE item_template
SET source_text = '临时洞府探幽 · 深层奇遇「壁上残诀」'
WHERE code = 'BREAKTHROUGH_PILL';

-- 5) game_config 新增探幽复杂事件调参（game_config 仅有 config_key/config_value/description/enabled 四列）
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('world.delve.complex_event_chance', '30', '探幽每层触发带选项复杂事件的百分比概率', 1),
    ('world.delve.complex_event_min_depth', '1', '复杂事件最早可在第几层触发', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);

-- 6) 退役旧探索事件子系统：删除仅服务于"探索事件"的表
--    （保留 player_exploration_state：探幽每日次数与情报仍依赖它）
DROP TABLE IF EXISTS player_exploration_session;
DROP TABLE IF EXISTS exploration_supply_template;
DROP TABLE IF EXISTS exploration_event_template;
