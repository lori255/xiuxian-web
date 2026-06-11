-- 收敛审计阶段：开关、fallback、覆盖率与删除条件核对
--
-- 目的：
-- 1. 汇总新链路开关当前值。
-- 2. 汇总 drop/reward/cost/effect 规则表覆盖现状。
-- 3. 汇总 legacy JSON / 旧表仍非空的数据规模。
-- 4. 汇总已迁移 owner_type 与 legacy 数据之间的覆盖缺口数量。
--
-- 说明：
-- - 本 SQL 只读，不修改数据。
-- - MySQL 8 可执行。
-- - 发现缺口时只记录到审计结果，不在本阶段直接修复。

SELECT '1. migration feature switches' AS check_name;

SELECT
    wanted.config_key,
    config.config_value,
    config.enabled
FROM (
    SELECT 'drop.npc.enabled' AS config_key
    UNION ALL SELECT 'drop.map_node.enabled'
    UNION ALL SELECT 'reward.daily-task.enabled'
    UNION ALL SELECT 'reward.secret-realm-step.enabled'
    UNION ALL SELECT 'reward.secret-realm-first-clear.enabled'
    UNION ALL SELECT 'cost.secret-realm-entry.enabled'
    UNION ALL SELECT 'reward.world-boss-tier.enabled'
    UNION ALL SELECT 'cost.sect-task.enabled'
    UNION ALL SELECT 'reward.sect-task.enabled'
    UNION ALL SELECT 'cost.long-task.enabled'
    UNION ALL SELECT 'reward.long-task.enabled'
    UNION ALL SELECT 'reward.achievement.enabled'
) wanted
LEFT JOIN game_config config ON config.config_key = wanted.config_key
ORDER BY wanted.config_key;

SELECT '2. drop_rule counts by owner and channel' AS check_name;

SELECT
    rule.owner_type,
    COALESCE(rule.drop_channel, '') AS drop_channel,
    COUNT(*) AS rules,
    SUM(rule.enabled = 1) AS enabled_rules
FROM drop_rule rule
GROUP BY rule.owner_type, COALESCE(rule.drop_channel, '')
ORDER BY rule.owner_type, drop_channel;

SELECT '3. drop_rule_item counts by owner and target type' AS check_name;

SELECT
    rule.owner_type,
    COALESCE(rule.drop_channel, '') AS drop_channel,
    item.target_type,
    COUNT(*) AS items,
    SUM(rule.enabled = 1 AND item.enabled = 1) AS enabled_items
FROM drop_rule rule
JOIN drop_rule_item item ON item.drop_rule_id = rule.id
GROUP BY rule.owner_type, COALESCE(rule.drop_channel, ''), item.target_type
ORDER BY rule.owner_type, drop_channel, item.target_type;

SELECT '4. reward_rule counts by owner' AS check_name;

SELECT
    rule.owner_type,
    COUNT(*) AS rules,
    SUM(rule.enabled = 1) AS enabled_rules
FROM reward_rule rule
GROUP BY rule.owner_type
ORDER BY rule.owner_type;

SELECT '5. reward_rule_item counts by owner and target type' AS check_name;

SELECT
    rule.owner_type,
    item.target_type,
    COUNT(*) AS items,
    SUM(rule.enabled = 1 AND item.enabled = 1) AS enabled_items
FROM reward_rule rule
JOIN reward_rule_item item ON item.reward_rule_id = rule.id
GROUP BY rule.owner_type, item.target_type
ORDER BY rule.owner_type, item.target_type;

SELECT '6. cost_rule counts by owner' AS check_name;

SELECT
    rule.owner_type,
    COUNT(*) AS rules,
    SUM(rule.enabled = 1) AS enabled_rules
FROM cost_rule rule
GROUP BY rule.owner_type
ORDER BY rule.owner_type;

SELECT '7. cost_rule_item counts by owner and target type' AS check_name;

SELECT
    rule.owner_type,
    item.target_type,
    COUNT(*) AS items,
    SUM(rule.enabled = 1 AND item.enabled = 1) AS enabled_items
FROM cost_rule rule
JOIN cost_rule_item item ON item.cost_rule_id = rule.id
GROUP BY rule.owner_type, item.target_type
ORDER BY rule.owner_type, item.target_type;

SELECT '8. effect_rule counts' AS check_name;

SELECT
    rule.owner_type,
    COUNT(*) AS rules,
    SUM(rule.enabled = 1) AS enabled_rules
FROM effect_rule rule
GROUP BY rule.owner_type
ORDER BY rule.owner_type;

SELECT
    rule.owner_type,
    item.effect_type,
    COUNT(*) AS items,
    SUM(rule.enabled = 1 AND item.enabled = 1) AS enabled_items
FROM effect_rule rule
JOIN effect_rule_item item ON item.effect_rule_id = rule.id
GROUP BY rule.owner_type, item.effect_type
ORDER BY rule.owner_type, item.effect_type;

SELECT '9. legacy JSON / legacy table non-empty counts' AS check_name;

SELECT 'npc_template.drop_table_json' AS legacy_name, COUNT(*) AS rows_count
FROM npc_template npc
WHERE npc.drop_table_json IS NOT NULL
  AND JSON_VALID(npc.drop_table_json)
  AND JSON_LENGTH(CAST(npc.drop_table_json AS JSON)) > 0
UNION ALL
SELECT 'map_node_item_drop', COUNT(*)
FROM map_node_item_drop legacy_drop
WHERE legacy_drop.enabled = 1
UNION ALL
SELECT 'daily_task_template.reward_json', COUNT(*)
FROM daily_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.reward_json AS JSON)) > 0
UNION ALL
SELECT 'sect_task_template.cost_json', COUNT(*)
FROM sect_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.cost_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.cost_json AS JSON)) > 0
UNION ALL
SELECT 'sect_task_template.reward_json', COUNT(*)
FROM sect_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.reward_json AS JSON)) > 0
UNION ALL
SELECT 'long_task_template.cost_json', COUNT(*)
FROM long_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.cost_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.cost_json AS JSON)) > 0
UNION ALL
SELECT 'long_task_template.reward_json', COUNT(*)
FROM long_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.reward_json AS JSON)) > 0
UNION ALL
SELECT 'achievement_template.reward_json', COUNT(*)
FROM achievement_template achievement
WHERE achievement.enabled = 1
  AND JSON_TYPE(CAST(achievement.reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(achievement.reward_json AS JSON)) > 0
UNION ALL
SELECT 'secret_realm_template.drop_table_json', COUNT(*)
FROM secret_realm_template realm
WHERE realm.enabled = 1
  AND JSON_VALID(realm.drop_table_json)
  AND JSON_LENGTH(CAST(realm.drop_table_json AS JSON)) > 0
UNION ALL
SELECT 'secret_realm_template.first_clear_reward_json', COUNT(*)
FROM secret_realm_template realm
WHERE realm.enabled = 1
  AND JSON_TYPE(CAST(realm.first_clear_reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(realm.first_clear_reward_json AS JSON)) > 0
UNION ALL
SELECT 'secret_realm_template.entry_cost_json', COUNT(*)
FROM secret_realm_template realm
WHERE realm.enabled = 1
  AND JSON_TYPE(CAST(realm.entry_cost_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(realm.entry_cost_json AS JSON)) > 0
UNION ALL
SELECT 'world_boss_template.contribution_reward_json', COUNT(*)
FROM world_boss_template boss
WHERE boss.enabled = 1
  AND JSON_VALID(boss.contribution_reward_json)
  AND JSON_LENGTH(CAST(boss.contribution_reward_json AS JSON)) > 0
UNION ALL
SELECT 'item_template.effect_json', COUNT(*)
FROM item_template item
WHERE item.enabled = 1
  AND JSON_TYPE(CAST(item.effect_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(item.effect_json AS JSON)) > 0
UNION ALL
SELECT 'reward_record.reward_json', COUNT(*)
FROM reward_record record
WHERE record.reward_json IS NOT NULL
  AND JSON_VALID(record.reward_json)
  AND JSON_LENGTH(CAST(record.reward_json AS JSON)) > 0
ORDER BY legacy_name;

SELECT '10. migrated owner coverage gap summary' AS check_name;

SELECT
    'NPC drop_rule missing for non-empty npc_template.drop_table_json' AS gap_name,
    COUNT(*) AS gap_count
FROM npc_template npc
WHERE npc.drop_table_json IS NOT NULL
  AND JSON_VALID(npc.drop_table_json)
  AND JSON_LENGTH(CAST(npc.drop_table_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule rule
      WHERE rule.owner_type = 'NPC'
        AND rule.owner_code = npc.code
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'MAP_NODE drop_rule missing for enabled map_node_item_drop',
    COUNT(DISTINCT legacy_drop.map_node_id)
FROM map_node_item_drop legacy_drop
JOIN map_node node ON node.id = legacy_drop.map_node_id
WHERE legacy_drop.enabled = 1
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule rule
      WHERE rule.owner_type = 'MAP_NODE'
        AND rule.owner_id = node.id
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'DAILY_TASK reward_rule missing for non-empty reward_json',
    COUNT(*)
FROM daily_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.reward_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      WHERE rule.owner_type = 'DAILY_TASK'
        AND rule.owner_code = task.code
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'SECT_TASK cost_rule missing for non-empty cost_json',
    COUNT(*)
FROM sect_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.cost_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.cost_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM cost_rule rule
      WHERE rule.owner_type = 'SECT_TASK'
        AND rule.owner_code = task.code
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'SECT_TASK reward_rule missing for non-empty reward_json',
    COUNT(*)
FROM sect_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.reward_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      WHERE rule.owner_type = 'SECT_TASK'
        AND rule.owner_code = task.code
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'LONG_TASK cost_rule missing for non-empty cost_json',
    COUNT(*)
FROM long_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.cost_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.cost_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM cost_rule rule
      WHERE rule.owner_type = 'LONG_TASK'
        AND rule.owner_code = task.code
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'LONG_TASK reward_rule missing for non-empty reward_json',
    COUNT(*)
FROM long_task_template task
WHERE task.enabled = 1
  AND JSON_TYPE(CAST(task.reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(task.reward_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      WHERE rule.owner_type = 'LONG_TASK'
        AND rule.owner_code = task.code
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'ACHIEVEMENT reward_rule missing for non-empty reward_json',
    COUNT(*)
FROM achievement_template achievement
WHERE achievement.enabled = 1
  AND JSON_TYPE(CAST(achievement.reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(achievement.reward_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      WHERE rule.owner_type = 'ACHIEVEMENT'
        AND rule.owner_code = achievement.code
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'SECRET_REALM_FIRST_CLEAR reward_rule missing for non-empty first_clear_reward_json',
    COUNT(*)
FROM secret_realm_template realm
WHERE realm.enabled = 1
  AND JSON_TYPE(CAST(realm.first_clear_reward_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(realm.first_clear_reward_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      WHERE rule.owner_type = 'SECRET_REALM_FIRST_CLEAR'
        AND rule.owner_code = realm.code
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'SECRET_REALM_ENTRY cost_rule missing for non-empty entry_cost_json',
    COUNT(*)
FROM secret_realm_template realm
WHERE realm.enabled = 1
  AND JSON_TYPE(CAST(realm.entry_cost_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(realm.entry_cost_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM cost_rule rule
      WHERE rule.owner_type = 'SECRET_REALM_ENTRY'
        AND rule.owner_code = realm.code
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'WORLD_BOSS_TIER reward_rule missing for reward tiers',
    COUNT(*)
FROM world_boss_reward_tier tier
JOIN world_boss_template boss ON boss.id = tier.boss_template_id
WHERE boss.enabled = 1
  AND tier.enabled = 1
  AND NOT EXISTS (
      SELECT 1
      FROM reward_rule rule
      WHERE rule.owner_type = 'WORLD_BOSS_TIER'
        AND rule.owner_code = CONCAT(boss.code, ':', tier.tier_code)
        AND rule.enabled = 1
  )
UNION ALL
SELECT
    'ITEM effect_rule missing for non-empty effect_json',
    COUNT(*)
FROM item_template item
WHERE item.enabled = 1
  AND JSON_TYPE(CAST(item.effect_json AS JSON)) = 'OBJECT'
  AND JSON_LENGTH(CAST(item.effect_json AS JSON)) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM effect_rule rule
      WHERE rule.owner_type = 'ITEM'
        AND rule.owner_code = item.code
        AND rule.enabled = 1
  )
ORDER BY gap_name;
