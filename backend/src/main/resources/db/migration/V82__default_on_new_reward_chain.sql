-- 默认开启落地阶段（V82）
--
-- 将 12 个新链路开关默认值翻为 true：
-- drop_rule / reward_rule / cost_rule + RewardGrantExecutor / CostRuleConsumeService
-- 成为默认执行路径。
-- 旧 JSON fallback 全部保留，作为运行时回滚兜底：
-- 将对应 config_value 改回 'false' 即可在 60 秒缓存窗口内回滚到旧链路，无需发版。
-- 删除旧 JSON / 旧表 / legacy adapter 属后续 4.8 删除阶段，本迁移不做。
--
-- 前置证据：docs/phase-default-on-observation-deletion-audit-result.md
-- （覆盖率缺口 0；默认开启观察 NEW_CHAIN_ERROR=0、业务 fallback=0；
--   12/12 链路真实业务动作 + reward_record_target 验证通过）

UPDATE game_config
SET config_value = 'true'
WHERE config_key IN (
    'reward.daily-task.enabled',
    'reward.achievement.enabled',
    'cost.sect-task.enabled',
    'reward.sect-task.enabled',
    'cost.long-task.enabled',
    'reward.long-task.enabled',
    'reward.secret-realm-first-clear.enabled',
    'cost.secret-realm-entry.enabled',
    'reward.secret-realm-step.enabled',
    'reward.world-boss-tier.enabled',
    'drop.npc.enabled',
    'drop.map_node.enabled'
);
