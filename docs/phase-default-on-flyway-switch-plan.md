# 默认开启落地阶段执行计划（V82）

> 本阶段是"总原则"序列中"再做默认切换"一步的落地，不是观察阶段、不是删除阶段。
> 前置：docs/phase-default-on-observation-deletion-audit-result.md 已完成，
> 结论为观察类阶段终止、reward/cost 收敛阶段无启动条件、删除前置只剩默认开启落地。

**Goal:** 以 Flyway V82 将 12 个新链路开关的默认值翻为 `true`，使新链路
（drop_rule / reward_rule / cost_rule + RewardGrantExecutor / CostRuleConsumeService）
成为默认执行路径；旧 JSON fallback 保留不动，作为运行时回滚的兜底。

**回滚机制:** `game_config` 是运行时配置，出现问题时
`UPDATE game_config SET config_value='false' WHERE config_key='<key>'`
即可在 60 秒缓存窗口内回滚到旧链路，无需发版、无需回滚 Flyway。

## 一、为什么是现在

```text
1. 覆盖率缺口 0（reward/cost/drop 全部），ITEM effect_rule 缺口属独立大项不在本范围。
2. 12 个开关已在受控验证库完成默认开启观察：NEW_CHAIN_ERROR=0、业务 fallback=0、
   12/12 链路真实业务动作 + reward_record_target 写入验证通过、成本/奖励资产闭环验证通过。
3. 本环境不存在真实预发，继续观察不再产生新信息。
4. 开关默认 false 时，删除条件永远无法满足；默认开启是删除阶段唯一真实前置。
```

## 二、本阶段做什么

```text
1. 新增 V82__default_on_new_reward_chain.sql：UPDATE 12 个开关默认值为 'true'。
2. 在真实 MySQL 8.4 验证库执行 Flyway 迁移并确认 schema version = 82。
3. 默认配置下烟测至少一条链路，确认新链路默认生效（reward_record_target 有写入）。
4. mvn test 通过。
5. npm run build 通过。
6. 禁止范围文件无新增 diff。
7. 输出结果文档 docs/phase-default-on-flyway-switch-result.md。
```

## 三、本阶段不做什么

```text
不删除任何旧 JSON / 旧表 / 旧 DTO / legacy adapter / fallback 代码。
不修改 Java 代码。
不修改前端代码。
不处理 effect_json 执行迁移。
不处理秘境步骤结构化。
不处理 EVENT_CHAIN / WORLD_NODE_DELVE 接入改造（属 4.8 的 B 类任务）。
不新增 Controller / HTTP 接口。
```

## 四、涉及开关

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

## 五、完成条件

```text
V82 已在真实 MySQL 8.4 验证库执行成功，12 个开关 config_value 全部为 'true'。
默认配置下至少一条链路烟测产生 reward_record_target。
mvn test 通过。
npm run build 通过。
结果文档已输出，roadmap 执行位置已更新。
```

## 六、完成后下一步判断

```text
默认开启在真实使用中稳定一个周期后，进入 4.8 删除阶段
（按审计结果文档的 A/B/C 分级：A 类摘除 fallback 与旧字段，B 类小改造并入 4.8，
C 类 effect_json 执行迁移 / 秘境步骤结构化保持独立大项）。
```
