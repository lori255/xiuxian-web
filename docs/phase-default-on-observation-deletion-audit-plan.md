# 默认开启持续观察与删除条件审计阶段执行计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. This is an observation and audit phase, not a schema migration, code migration, or deletion phase.

**Goal:** 在不新增迁移、不删除旧字段的前提下，把 12 个已验证开关放入受控预发默认开启观察窗口，统计新链路、fallback、异常日志和数据写入结果，并输出旧 JSON / 旧表 / 旧 DTO / legacy adapter 的删除条件审计结论。

**Architecture:** 本阶段只操作受控验证库或预发环境中的 `game_config`，复用现有业务接口和已有审计 SQL。所有结论写入结果文档；如果发现 reward/cost 真实迁移缺口，只能回到单一 `reward/cost 规则收敛阶段`，不得拆分模块阶段，也不得把 reward_rule 和 cost_rule 拆成两个阶段计划。

**Tech Stack:** Markdown、MySQL 8.4、Spring Boot 本地/预发服务、`docker exec mysql`、`curl`、`rg`、现有 Maven/NPM 验证命令。

---

## 一、是否需要下一步

需要。

理由：

```text
开关预发默认开启与 fallback 观测阶段已完成 12 个开关的受控验证库真实业务动作观测。
但这只是短时受控动作，不等于预发默认开启后的持续稳定性。
旧 JSON / 旧表 / 旧 DTO / legacy adapter 删除条件仍未满足。
当前不需要新增 reward_rule / cost_rule 迁移。
当前不能直接进入 4.8 删除阶段。
```

本阶段要回答：

```text
12 个开关是否可以在预发环境默认开启一段观察窗口。
观察窗口内 NEW_CHAIN_ERROR 是否为 0。
观察窗口内 fallback 是否只来自 CONFIG_DISABLED 或 EXPECTED_NO_RULE。
reward_record_target / cost_rule 消费 / 玩家资产变化是否符合预期。
哪些旧字段、旧表、旧 DTO、legacy adapter 已接近删除条件。
哪些旧项仍必须保留，以及缺什么前置条件。
```

## 二、还缺什么

```text
缺持续观察窗口，而不是缺新表。
缺异常日志和 fallback 次数统计，而不是缺 reward/cost 按模块迁移。
缺删除条件逐项审计，而不是直接删除旧 JSON。
缺 effect_json 实际执行迁移结论，该项是独立大项，不混入本阶段。
缺 SKILL_MANUAL 真实玩家动作入口确认；MAP_NODE GATHER 已完成真实业务动作观测。
```

如果本阶段发现 reward/cost 覆盖率或真实业务动作确实有迁移缺口：

```text
不得新增 4.7-K / 4.7-L / 4.7-M。
不得新增按 daily / sect / long / achievement / secret / world 拆分的小阶段。
只能启动一个合并的 reward/cost 规则收敛阶段。
该收敛阶段必须一次性盘点并处理全部剩余 reward/cost 缺口。
不得把 reward_rule 和 cost_rule 拆成两个阶段、两份计划或两条推进链。
唯一允许的后续计划文档名称为 docs/phase-reward-cost-convergence-plan.md，且只有真实缺口被覆盖率 SQL 或业务观测证明后才创建。
```

## 三、阶段目标

本阶段只做：

```text
1. 在受控验证库或预发环境开启 12 个新链路开关。
2. 保持观察窗口。
3. 采集 reward_record / reward_record_target / cost 消费 / 玩家资产变化。
4. 采集 NEW_CHAIN_ERROR、fallback 日志和异常日志。
5. 执行覆盖率 SQL 复核。
6. 输出旧 JSON / 旧表 / 旧 DTO / legacy adapter 删除条件审计表。
7. 输出是否可以进入删除准备阶段的判断。
```

本阶段不做：

```text
不新增 Flyway。
不修改 Java 代码。
不修改前端代码。
不新增 Controller 或 HTTP 接口。
不新增 reward_rule / cost_rule 迁移。
不删除旧 JSON / 旧表 / 旧 DTO / legacy adapter。
不把 reward_record.reward_json 改为只读结构化表。
不处理 effect_json 实际执行迁移。
不处理秘境步骤结构化模型。
```

## 四、观察开关范围

观察窗口内开启以下 12 个开关：

```text
reward.daily-task.enabled
reward.achievement.enabled
cost.sect-task.enabled
reward.sect-task.enabled
cost.long-task.enabled
reward.long-task.enabled
reward.secret-realm-first-clear.enabled
cost.secret-realm-entry.enabled
reward.secret-realm-step.enabled
reward.world-boss-tier.enabled
drop.npc.enabled
drop.map_node.enabled
```

注意：

```text
只允许在受控验证库或预发环境执行。
不得提交 Flyway 修改默认值。
不得直接修改生产默认值。
执行前后必须记录原始值和恢复值。
```

## 五、执行步骤

### Step 1：记录观察窗口开始状态

执行：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 <<'SQL'
SET @window_start := NOW();
SELECT @window_start AS window_start;

SELECT config_key, config_value, enabled
FROM game_config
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
)
ORDER BY config_key;

SELECT COUNT(*) AS reward_record_count_before FROM reward_record;
SELECT COUNT(*) AS reward_record_target_count_before FROM reward_record_target;
SQL
```

记录到结果文档：

```text
window_start
12 个开关开启前 config_value
reward_record_count_before
reward_record_target_count_before
```

### Step 2：执行覆盖率复核

执行：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 < docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

必须记录：

```text
NPC drop_rule 缺口
MAP_NODE drop_rule 缺口
DAILY_TASK reward_rule 缺口
ACHIEVEMENT reward_rule 缺口
SECT_TASK cost_rule / reward_rule 缺口
LONG_TASK cost_rule / reward_rule 缺口
SECRET_REALM_ENTRY cost_rule 缺口
SECRET_REALM_STEP / SECRET_REALM_FIRST_CLEAR reward_rule 缺口
WORLD_BOSS_TIER reward_rule 缺口
ITEM effect_rule 缺口
```

判定：

```text
如果 reward/cost/drop 覆盖缺口为 0：继续本阶段。
如果 reward/cost 发现真实迁移缺口：停止默认开启，不进入删除，记录为 reward/cost 规则收敛阶段候选。
如果只有 ITEM effect_rule 缺口：记录为 effect_json 独立大项，不阻塞 reward/cost/drop 观察。
```

### Step 3：开启 12 个开关

执行：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 <<'SQL'
UPDATE game_config
SET config_value='true',
    updated_at=NOW()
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

SELECT config_key, config_value
FROM game_config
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
)
ORDER BY config_key;
SQL
```

缓存处理：

```text
如果后端正在运行，直接 SQL UPDATE 后必须重启后端，或等待 GameConfigService 60 秒缓存窗口。
本阶段推荐重启后端，避免缓存误判。
```

### Step 4：启动或重启后端

执行：

```bash
cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47j_v81 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_DATABASE=12 \
JWT_SECRET=0123456789abcdef0123456789abcdef \
SERVER_PORT=18080 \
mvn spring-boot:run
```

记录：

```text
Flyway validate 结果。
当前 schema version。
服务启动端口。
启动日志中是否出现 ERROR。
```

### Step 5：观察窗口

最小观察窗口：

```text
受控验证库：15 分钟。
真实预发环境：至少 1 个业务低峰窗口。
```

观察期间执行两类动作：

```text
1. 自然流量或手工真实业务动作。
2. 覆盖关键链路的烟测动作。
```

关键链路烟测动作：

```text
DAILY_TASK：POST /api/goals/DAILY_BATTLE_1/claim
ACHIEVEMENT：POST /api/inventory/use 触发 FIRST_PILL_USE
SECT_TASK：POST /api/sects/tasks/SECT_DONATE_STONES/complete
LONG_TASK：POST /api/long-tasks/start + /api/long-tasks/{id}/claim
SECRET_REALM：POST /api/explore/secret-realm/start + /advance + /claim
WORLD_BOSS：POST /api/world-boss/{spawnId}/claim
NPC_DROP：POST /api/battle/npc/start + /api/battle/{roomId}/action
MAP_NODE_DROP：POST /api/world/action {"actionCode":"GATHER"}
```

说明：

```text
烟测动作可以复用 phase-toggle-preprod-observation-result.md 中已验证过的模板。
如果真实预发有自然流量，应优先记录自然流量证据。
SKILL_MANUAL 若没有明确玩家动作入口，本阶段只记录“入口待确认”，不得因此新增迁移阶段。
```

### Step 6：采集数据库结果

执行：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 <<'SQL'
SELECT source_type, COUNT(*) AS record_count
FROM reward_record
GROUP BY source_type
ORDER BY source_type;

SELECT r.source_type, t.target_type, t.target_code, COUNT(*) AS target_count, SUM(t.quantity) AS quantity_sum
FROM reward_record_target t
JOIN reward_record r ON r.id = t.reward_record_id
GROUP BY r.source_type, t.target_type, t.target_code
ORDER BY r.source_type, t.target_type, t.target_code;

SELECT r.source_type, COUNT(*) AS legacy_like_records
FROM reward_record r
LEFT JOIN reward_record_target t ON t.reward_record_id = r.id
WHERE t.id IS NULL
GROUP BY r.source_type
ORDER BY r.source_type;
SQL
```

记录：

```text
每类 source_type 的 reward_record 数量。
每类 source_type 的 reward_record_target 数量。
没有 reward_record_target 的 reward_record 数量。
是否存在新链路应写 target 但实际未写 target 的记录。
```

### Step 7：采集日志和 fallback 分类

执行：

```bash
rg -n "NEW_CHAIN_ERROR|Falling back|fallback|Fallback|ERROR|WARN" backend/target 2>/dev/null || true
```

如果后端日志输出在终端或外部日志系统：

```text
保存观察窗口内 WARN / ERROR 摘要到结果文档。
按 CONFIG_DISABLED / EXPECTED_NO_RULE / NEW_CHAIN_ERROR / LEGACY_ONLY_PATH 分类。
```

判定：

```text
CONFIG_DISABLED 在默认开启观察窗口内不应出现，除非有人临时关闭开关。
EXPECTED_NO_RULE 可以出现，但必须解释对应规则为什么不存在或被禁用。
NEW_CHAIN_ERROR 出现即阻塞删除阶段。
LEGACY_ONLY_PATH 出现即说明该入口尚未切新链路，不能删除对应旧逻辑。
```

### Step 8：恢复开关

如果本阶段只在受控验证库执行，观察结束后恢复为 false：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 <<'SQL'
UPDATE game_config
SET config_value='false',
    updated_at=NOW()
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

SELECT config_key, config_value
FROM game_config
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
)
ORDER BY config_key;
SQL
```

如果本阶段在真实预发环境执行：

```text
是否恢复 false 由预发发布策略决定。
结果文档必须写明最终状态。
不得把预发默认开启写入 Flyway。
```

### Step 9：删除条件审计

逐项审计以下遗留项：

```text
npc_template.drop_table_json
map_node_item_drop
daily_task_template.reward_json
sect_task_template.cost_json
sect_task_template.reward_json
long_task_template.cost_json
long_task_template.reward_json
achievement_template.reward_json
secret_realm_template.drop_table_json
secret_realm_template.entry_cost_json
secret_realm_template.first_clear_reward_json
world_boss_template.contribution_reward_json
item_template.effect_json
RewardService.grant(rewardJson)
LegacyNpcDropSourceAdapter
MapNodeDropRelationProvider
LegacyItemEffectAdapter
/api/items/catalog
ItemCatalogResponse
ItemCatalogSourceResponse
ItemCatalogSourceService
frontend sourceTypeLabels / format.ts 旧业务映射
reward_record.reward_json
```

每项必须输出：

```text
旧项名称。
当前是否仍被真实执行链路依赖。
替代的新模型 / 新表 / 新接口 / 新服务。
当前删除条件是否满足。
未满足条件。
下一步动作：保留 / 标记删除准备 / 进入独立大项 / 可进入删除阶段候选。
```

审计规则：

```text
只要存在 fallback 依赖，就不能删除。
只要线上或预发默认开启观察不足，就不能删除。
只要 effect_json 实际执行未迁移，就不能删除 item_template.effect_json / LegacyItemEffectAdapter。
只要 /api/items/catalog 仍被前端或后端调用，就不能删除旧 catalog DTO。
只要 reward_record 查询仍读 reward_json，就不能删除 reward_record.reward_json。
```

## 六、结果文档

本阶段执行结果必须写入：

```text
docs/phase-default-on-observation-deletion-audit-result.md
```

结果文档必须包含：

```text
一、是否执行默认开启观察
二、观察环境和窗口
三、12 个开关开启前后状态
四、覆盖率 SQL 结果
五、业务动作或自然流量证据
六、reward_record / reward_record_target 统计
七、fallback 分类统计
八、异常日志和 NEW_CHAIN_ERROR 结果
九、删除条件审计表
十、是否需要 reward/cost 规则收敛阶段
十一、是否可以进入 4.8 删除阶段
十二、未完成事项
十三、下一步建议
```

## 七、完成条件

本阶段完成条件：

```text
结果文档已写入 docs/phase-default-on-observation-deletion-audit-result.md。
12 个开关观察窗口有明确执行或暂缓结论。
NEW_CHAIN_ERROR / fallback / reward_record_target 已有统计。
旧 JSON / 旧表 / 旧 DTO / legacy adapter 删除条件已有逐项结论。
明确说明是否需要下一步。
明确说明下一步缺什么。
```

本阶段不能以以下事项作为完成：

```text
只写计划不执行观察。
只说测试通过但没有观察窗口证据。
只说旧字段可以删但没有逐项删除条件。
只发现 reward/cost 小缺口后新增模块阶段。
只因为本阶段执行困难就直接进入 4.8 删除。
```

## 八、风险点

```text
GameConfigService 60 秒缓存可能导致开关状态误判。
受控验证库短时烟测不能替代真实预发持续观察。
reward_record_target 只证明新 executor 写入，不证明所有查询已切结构化表。
旧 reward_record.reward_json 仍可能被记录页或审计查询读取。
MAP_NODE SKILL_MANUAL 缺真实玩家动作入口确认。
effect_json 实际执行迁移仍是独立大项。
旧 catalog DTO 删除需要确认前端和后端完全不再调用 /api/items/catalog。
```

## 九、完成后如何判断下一步

执行本阶段后只允许三类结论：

```text
1. 删除条件仍不满足：输出删除准备清单，继续补缺口，不新增迁移阶段。
2. 发现 reward/cost 真实迁移缺口：只允许进入单一 reward/cost 规则收敛阶段。
3. 删除条件全部满足：再设计 4.8 删除阶段计划；删除阶段必须单独计划、单独验证、可回滚。
```

禁止：

```text
禁止直接在本阶段删除旧字段。
禁止把本阶段拆成多个 reward/cost 子阶段。
禁止把 reward_rule 和 cost_rule 拆成两个后续阶段计划。
禁止为了推进计划而忽略删除条件。
```
