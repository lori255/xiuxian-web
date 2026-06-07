-- V35 传送阵：map_node 加 has_teleport 标记，播种各区域传送阵节点，实现瞬移并收取灵石费用。
--   每个区域≥1 传送阵，相对大的地点（MARKET、PORT、SECT 等）默认有传送阵。
--   传送需已发现目标节点，收取基础费用(配 game_config)，瞬间抵达（travelSeconds=0）。

-- 1) map_node 加 has_teleport 列
ALTER TABLE map_node ADD COLUMN has_teleport TINYINT DEFAULT 0 COMMENT '是否有传送阵(0=无,1=有)';

-- 2) player_teleport_log 表（记录传送记录，用于冷却判定）
CREATE TABLE IF NOT EXISTS player_teleport_log (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    from_node_id BIGINT NOT NULL,
    to_node_id BIGINT NOT NULL,
    spirit_stone_cost INT DEFAULT 0,
    teleported_at DATETIME NOT NULL,
    INDEX idx_player_time (player_id, teleported_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='玩家传送记录';

-- 3) game_config 传送基础费用和冷却（先简单全局配，后续可按距离/区域调整）
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('world.teleport.base_cost', '50', '传送阵基础灵石消耗', 1),
    ('world.teleport.cost_per_minute', '5', '传送费用每分钟路程加成（按最短路径 travel_seconds 折算分钟）', 1),
    ('world.teleport.cooldown_seconds', '300', '传送冷却时间（秒）', 1)
ON DUPLICATE KEY UPDATE description = VALUES(description), enabled = VALUES(enabled);

-- 3) 播种传送阵节点（按区域至少一个；MARKET/PORT 等大型地点优先）
--    以 region_id 分组，每组取 MARKET > PORT > FIELD > 其他的首个节点标记传送阵。
--    V1 播种了 region 2001~2010，每个 region 至少一个 node；我们按 node_type 优先级标记。

-- 青云平原区域(2001): 青云坊 MARKET
UPDATE map_node SET has_teleport = 1 WHERE code = 'QINGYUN_MARKET';

-- 百草灵田区域(2002): 百草灵田 HERB_FIELD
UPDATE map_node SET has_teleport = 1 WHERE code = 'SPIRIT_FIELD_NODE';

-- 迷雾林区域(2003): 迷雾林 FOREST
UPDATE map_node SET has_teleport = 1 WHERE code = 'MIST_FOREST_NODE';

-- 临时洞府区域(2004): 临时洞府 CAVE
UPDATE map_node SET has_teleport = 1 WHERE code = 'CAVE_ABODE_NODE';

-- 断碑遗迹区域(2005): 断碑遗迹 RUINS
UPDATE map_node SET has_teleport = 1 WHERE code = 'ANCIENT_RUINS_NODE';

-- 裂矿坑区域(2006): 裂矿坑 MINE
UPDATE map_node SET has_teleport = 1 WHERE code = 'SHATTERED_MINE_NODE';

-- 渡口区域(2007): 东荒渡口 FERRY
UPDATE map_node SET has_teleport = 1 WHERE code = 'EAST_BARREN_FERRY';

-- 云炉天市区域(2008): 云炉天市 MARKET
UPDATE map_node SET has_teleport = 1 WHERE code = 'CLOUDFORGE_MARKET';

-- 黄泉旧都区域(2009): 黄泉旧都 NECROPOLIS
UPDATE map_node SET has_teleport = 1 WHERE code = 'YELLOW_SPRING_NECROPOLIS';

-- 星墟虚境区域(2010): 星墟虚境 VOID
UPDATE map_node SET has_teleport = 1 WHERE code = 'STAR_VOID_REALM';
