# 收敛审计阶段执行计划：开关、fallback、覆盖率与删除条件核对

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 4.7-J 后停止继续机械新增迁移阶段，统一核对所有已落地新链路的开关状态、fallback 调用、覆盖率和删除条件，判断哪些旧 JSON/旧表/旧 DTO 可以进入默认切换或删除准备。

**Architecture:** 本阶段默认只做审计文档、只读 SQL、日志/配置盘点和验证清单，不新增业务模型、不新增 Flyway、不切换默认开关。只有当审计证明缺少必要观测能力时，才允许追加最小日志/指标改动，并必须单独说明原因。

**Tech Stack:** Markdown、MySQL 8 只读 SQL、Spring Boot 配置盘点、Java grep/测试、Vue/Vite build 验证。

---

## 一、阶段目标

本阶段目标不是迁移新表，也不是继续新增 `reward_rule/cost_rule` 批次。

本阶段只回答：

```text
哪些新链路已经具备默认开启条件。
哪些新链路仍需要 fallback。
哪些旧 JSON / 旧表 / 旧 DTO 只是删除准备问题。
哪些遗留项还被真实执行链路依赖。
哪些项必须暂缓，不应继续钻入局部重构。
```

阶段产物：

```text
docs/phase-convergence-toggle-and-fallback-audit-result.md
docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

可选产物：

```text
如果发现缺少必要观测能力，可新增极小范围 fallback 计数或日志，但必须先在结果文档中说明为什么现有日志不足。
```

## 二、本阶段明确不做

禁止：

```text
不新增 reward_rule / cost_rule 迁移批次。
不新增 4.7-K / 4.7-L / 4.7-M 等按模块拆分阶段。
不把 reward_rule 和 cost_rule 拆成两个后续阶段计划。
不新增 Flyway，除非审计发现必须补配置或观测表，且需要先单独说明。
不修改默认开关为 true。
不删除旧 JSON 字段。
不删除旧表。
不删除旧 DTO。
不删除 legacy adapter。
不修改前端页面。
不修改实际业务执行链路。
不把秘境步骤结构强行塞进 reward_rule。
不把 item_template.effect_json 的实际执行迁移混入本阶段。
```

## 三、审计对象

### 1. 开关

必须审计这些开关：

```text
drop.npc.enabled
drop.map_node.enabled
reward.daily-task.enabled
reward.secret-realm-step.enabled
reward.secret-realm-first-clear.enabled
cost.secret-realm-entry.enabled
reward.world-boss-tier.enabled
cost.sect-task.enabled
reward.sect-task.enabled
cost.long-task.enabled
reward.long-task.enabled
reward.achievement.enabled
```

审计内容：

```text
game_config 中是否存在。
默认值是否仍为 false。
对应新链路是否已有 provider/service。
对应旧 fallback 是否仍存在。
是否已有覆盖率 SQL。
是否已有测试覆盖新链路优先和 fallback。
是否具备预发开启条件。
```

### 2. 已迁移但未删除的旧数据

必须审计：

```text
npc_template.drop_table_json
map_node_item_drop
daily_task_template.reward_json
sect_task_template.cost_json
sect_task_template.reward_json
long_task_template.cost_json
long_task_template.reward_json
achievement_template.reward_json
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
world_boss_template.contribution_reward_json
```

审计内容：

```text
新表覆盖率是否为 0 缺口。
旧字段是否仍被执行链路读取。
旧字段是否仍被配置/初始化逻辑写入。
删除前置条件缺什么。
```

### 3. 不应混入本阶段的大项

只记录，不拆计划：

```text
item_template.effect_json 实际执行迁移。
secret_realm_template.drop_table_json 秘境步骤结构化。
ItemCatalogSourceResponse / ItemCatalogSourceService 统一替换。
player_long_task.cost_json / reward_json 实例快照结构化。
reward_record.reward_json 最终删除。
```

## 四、只读 SQL 计划

新增：

```text
docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

SQL 必须只读，不允许修改数据。

必须输出：

```text
1. 所有相关 game_config 开关当前值。
2. drop_rule 按 owner_type/drop_channel 的数量和 enabled 数量。
3. drop_rule_item 按 owner_type/target_type 的数量和 enabled 数量。
4. reward_rule 按 owner_type 的数量和 enabled 数量。
5. reward_rule_item 按 owner_type/target_type 的数量和 enabled 数量。
6. cost_rule 按 owner_type 的数量和 enabled 数量。
7. cost_rule_item 按 owner_type/target_type 的数量和 enabled 数量。
8. effect_rule / effect_rule_item 当前数量。
9. legacy JSON 非空数量。
10. 已迁移 owner_type 的缺口摘要。
```

缺口摘要要求：

```text
只做汇总计数，不在本阶段展开修复。
如果发现缺口，记录到结果文档，不直接修。
```

## 五、代码依赖盘点

必须用 `rg` 或等价命令输出依赖摘要。

命令：

```bash
rg -n "RewardService\\.grant|rewardRuleGrantService|costRuleConsumeService|drop\\.npc|drop\\.map_node|reward\\.|cost\\." backend/src/main/java/com/xiuxian/game
rg -n "ItemCatalogSourceResponse|ItemCatalogSourceService|ItemCatalogResponse|itemCatalog\\(|LegacyNpcDropSourceAdapter|MapNodeDropRelationProvider|LegacyItemEffectAdapter" backend/src/main/java frontend/src
rg -n "getEffectJson|effectJson|effect_rule|EffectRule|LegacyItemEffectAdapter" backend/src/main/java frontend/src
```

结果文档只记录摘要，不粘贴超长输出。

## 六、执行任务清单

### Task 1：生成只读审计 SQL

文件：

```text
docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

步骤：

- [ ] 写入 game_config 开关查询。
- [ ] 写入 drop_rule / drop_rule_item 聚合查询。
- [ ] 写入 reward_rule / reward_rule_item 聚合查询。
- [ ] 写入 cost_rule / cost_rule_item 聚合查询。
- [ ] 写入 effect_rule / effect_rule_item 聚合查询。
- [ ] 写入 legacy JSON 非空数量查询。
- [ ] 写入 owner_type 覆盖缺口汇总查询。
- [ ] 确认 SQL 中没有 `INSERT`、`UPDATE`、`DELETE`、`ALTER`、`CREATE`、`DROP`。

验证：

```bash
rg -n "INSERT|UPDATE|DELETE|ALTER|CREATE|DROP" docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

预期：

```text
无输出
```

### Task 2：在真实 MySQL 8.4 验证库执行审计 SQL

前置：

```text
使用已跑到 V81 的验证库，或新建验证库并让 Flyway 跑到最新。
```

命令示例：

```bash
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 < docs/sql/phase-convergence-toggle-and-fallback-audit.sql
```

记录：

```text
每个开关当前值。
各 rule 表数量。
legacy JSON 非空数量。
缺口摘要。
```

### Task 3：代码依赖摘要

执行命令：

```bash
rg -n "RewardService\\.grant|rewardRuleGrantService|costRuleConsumeService|drop\\.npc|drop\\.map_node|reward\\.|cost\\." backend/src/main/java/com/xiuxian/game
rg -n "ItemCatalogSourceResponse|ItemCatalogSourceService|ItemCatalogResponse|itemCatalog\\(|LegacyNpcDropSourceAdapter|MapNodeDropRelationProvider|LegacyItemEffectAdapter" backend/src/main/java frontend/src
rg -n "getEffectJson|effectJson|effect_rule|EffectRule|LegacyItemEffectAdapter" backend/src/main/java frontend/src
```

结果文档必须归类：

```text
仍真实执行依赖。
只读展示依赖。
fallback 依赖。
删除准备依赖。
暂缓大项。
```

### Task 4：输出收敛审计结果文档

新增：

```text
docs/phase-convergence-toggle-and-fallback-audit-result.md
```

必须包含：

```text
一、审计结论
二、开关当前状态
三、rule 表覆盖摘要
四、legacy JSON / 旧表非空摘要
五、fallback 依赖摘要
六、可以优先进入预发默认开启的候选项
七、仍不应开启或删除的项
八、必须暂缓的大项
九、是否需要继续 reward_rule/cost_rule 迁移
十、下一步建议
```

结论必须明确：

```text
是否需要新迁移阶段。
是否只需要默认开启和观测。
是否存在必须合并处理的剩余 reward_rule/cost_rule 项。
```

### Task 5：更新总路线文档

修改：

```text
docs/xiuxian_next_phases_roadmap.md
```

要求：

```text
新增本阶段计划文档链接。
审计结果完成后新增结果文档链接。
更新当前执行位置。
如果审计结论是不需要继续迁移，明确写入“暂停新增迁移阶段，进入开关/删除条件收敛”。
```

## 七、验证方式

本阶段默认不改业务代码，因此验证以文档和 SQL 为主。

必须执行：

```bash
git diff --check -- docs/phase-convergence-toggle-and-fallback-audit-plan.md docs/sql/phase-convergence-toggle-and-fallback-audit.sql docs/phase-convergence-toggle-and-fallback-audit-result.md docs/xiuxian_next_phases_roadmap.md
```

如果只新增计划文档、尚未执行审计 SQL，则至少执行：

```bash
git diff --check -- docs/phase-convergence-toggle-and-fallback-audit-plan.md docs/xiuxian_next_phases_roadmap.md
```

如果本阶段后续发现必须改代码，则必须额外执行：

```bash
cd backend
mvn test

cd frontend
npm run build
```

并按路线文档检查禁止范围。

## 八、完成条件

本阶段完成必须满足：

```text
只读审计 SQL 已执行。
审计结果文档已写入 docs。
总路线文档已更新。
明确是否需要继续 reward_rule/cost_rule 迁移。
明确哪些开关可以优先预发开启。
明确哪些旧字段/旧表/旧 DTO 仍不能删除。
没有新增无必要迁移阶段。
```

## 九、风险点

```text
把“开关默认 false”误判成“还没迁移”，导致重复迁移。
把“旧字段非空”误判成“仍必须保留”，忽略删除条件审计。
把 effect_json 和秘境步骤结构混进 reward/cost 收尾，扩大阶段范围。
用单个覆盖率 SQL 代替线上 fallback 观测，证据不足。
直接删除旧 DTO，破坏仍复用 ItemCatalogSourceResponse 的业务接口。
```

## 十、阶段后决策

审计完成后只允许三类结论：

```text
1. 进入开关预发默认开启与观测阶段。
2. 进入合并型 reward_rule/cost_rule 收尾阶段，但必须证明确实存在未迁移项；该阶段只能有一份计划文档，且不得再拆成 reward_rule 和 cost_rule 两条推进链。
3. 暂停迁移，转入 effect_json 实际执行迁移、秘境步骤结构化、旧来源 DTO 替换等独立大项之一。
```

禁止结论：

```text
继续拆 4.7-K / 4.7-L。
把 reward_rule 和 cost_rule 拆成两个阶段计划。
在没有审计证据的情况下删除旧字段。
在没有默认开启验证的情况下声称旧 JSON 可删除。
```
