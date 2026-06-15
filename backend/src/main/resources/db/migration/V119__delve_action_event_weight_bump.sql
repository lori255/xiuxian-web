-- 探幽事件「总是同一个」体验修复的数值侧：把行动事件单条权重 5 → 10，
-- 让原高级行动（采集/搜寻/侦查/破阵/挑战…）在事件池里更常出现，而不是被
-- 权重 20 的签名事件长期盖过。配合代码侧「同一层事件不连续重复」一起改善多样性。
-- 仍可经 GM 配置后台继续调（0=关闭行动事件）。

UPDATE game_config
SET config_value = '10'
WHERE config_key = 'world.delve.action_event_weight';
