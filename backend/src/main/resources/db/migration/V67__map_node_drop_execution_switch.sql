-- 阶段 4.0：地图节点掉落新执行链路开关
--
-- 默认关闭，确保上线后仍走旧 map_node_item_drop + RewardService.grant()。
-- 仅当配置显式改为 true 且 MAP_NODE 存在 enabled drop_rule/drop_channel 时，才试点使用 DropService + RewardGrantExecutor。

INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'drop.map_node.enabled', 'false', '地图节点掉落是否启用 drop_rule 新执行链路', 1
WHERE NOT EXISTS (
    SELECT 1
    FROM game_config
    WHERE config_key = 'drop.map_node.enabled'
);
