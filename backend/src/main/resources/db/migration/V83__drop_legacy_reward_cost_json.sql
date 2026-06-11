-- 阶段 4.8：旧 JSON / 旧表 / 迁移开关删除
--
-- 前置：V82 已默认开启全部新链路；4.8 代码层已摘除全部 fallback 与开关检查，
-- 执行与展示均只读 drop_rule / reward_rule / cost_rule / reward_record_target。
-- 回滚方案：执行前对目标库 mysqldump 备份；被删列均可由规则表数据反推。
--
-- 第一步：历史 reward_record（旧链路写入，无 reward_record_target）按旧格式
-- {exp, spiritStone, items:[{code, quantity}]} 回填结构化 target，保证记录页展示完整。

INSERT INTO reward_record_target
    (id, reward_record_id, player_id, target_type, target_id, target_code, quantity, bind_type, created_at)
SELECT
    8300000000000000000 + ROW_NUMBER() OVER (ORDER BY r.id),
    r.id,
    r.player_id,
    'STAT',
    NULL,
    'EXP',
    CAST(JSON_EXTRACT(r.reward_json, '$.exp') AS SIGNED),
    NULL,
    r.created_at
FROM reward_record r
LEFT JOIN reward_record_target t ON t.reward_record_id = r.id
WHERE t.id IS NULL
  AND JSON_EXTRACT(r.reward_json, '$.exp') IS NOT NULL
  AND CAST(JSON_EXTRACT(r.reward_json, '$.exp') AS SIGNED) > 0;

INSERT INTO reward_record_target
    (id, reward_record_id, player_id, target_type, target_id, target_code, quantity, bind_type, created_at)
SELECT
    8310000000000000000 + ROW_NUMBER() OVER (ORDER BY r.id),
    r.id,
    r.player_id,
    'CURRENCY',
    NULL,
    'SPIRIT_STONE',
    CAST(JSON_EXTRACT(r.reward_json, '$.spiritStone') AS SIGNED),
    NULL,
    r.created_at
FROM reward_record r
LEFT JOIN reward_record_target t ON t.reward_record_id = r.id
WHERE t.id IS NULL
  AND JSON_EXTRACT(r.reward_json, '$.spiritStone') IS NOT NULL
  AND CAST(JSON_EXTRACT(r.reward_json, '$.spiritStone') AS SIGNED) > 0;

INSERT INTO reward_record_target
    (id, reward_record_id, player_id, target_type, target_id, target_code, quantity, bind_type, created_at)
SELECT
    8320000000000000000 + ROW_NUMBER() OVER (ORDER BY r.id, jt.item_code),
    r.id,
    r.player_id,
    'ITEM',
    it.id,
    jt.item_code,
    jt.item_quantity,
    'BOUND',
    r.created_at
FROM reward_record r
JOIN JSON_TABLE(r.reward_json, '$.items[*]' COLUMNS (
        item_code VARCHAR(128) COLLATE utf8mb4_unicode_ci PATH '$.code',
        item_quantity INT PATH '$.quantity'
    )) jt
LEFT JOIN reward_record_target t ON t.reward_record_id = r.id
LEFT JOIN item_template it ON it.code = jt.item_code
WHERE t.id IS NULL
  AND jt.item_code IS NOT NULL
  AND jt.item_code <> ''
  AND jt.item_quantity > 0;

-- 第二步：删除旧 JSON 列与旧表。
-- secret_realm_template.drop_table_json 保留（仍承载步骤结构，属秘境步骤结构化独立大项）。
-- item_template.effect_json 保留（effect_json 执行迁移独立大项）。

ALTER TABLE reward_record DROP COLUMN reward_json;
ALTER TABLE daily_task_template DROP COLUMN reward_json;
ALTER TABLE sect_task_template DROP COLUMN cost_json;
ALTER TABLE sect_task_template DROP COLUMN reward_json;
ALTER TABLE long_task_template DROP COLUMN cost_json;
ALTER TABLE long_task_template DROP COLUMN reward_json;
ALTER TABLE player_long_task DROP COLUMN cost_json;
ALTER TABLE player_long_task DROP COLUMN reward_json;
ALTER TABLE achievement_template DROP COLUMN reward_json;
ALTER TABLE secret_realm_template DROP COLUMN entry_cost_json;
ALTER TABLE secret_realm_template DROP COLUMN first_clear_reward_json;
ALTER TABLE world_boss_template DROP COLUMN contribution_reward_json;
ALTER TABLE npc_template DROP COLUMN drop_table_json;

DROP TABLE IF EXISTS map_node_item_drop;

-- 第三步：删除 12 个迁移期开关（新链路已是唯一路径，开关不再有语义）。

DELETE FROM game_config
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
