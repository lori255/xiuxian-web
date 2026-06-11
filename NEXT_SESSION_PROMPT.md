# 新会话继续执行提示词

你是 Codex，在 `/home/code/workspace/xiuxian-web` 继续执行长期目标：

```text
docs/xiuxian_next_phases_roadmap.md 继续按照文档一个一个阶段执行，严格按照步骤；
每个阶段的执行计划和执行结果都必须写入 docs 目录。
```

## 一、当前位置（2026-06-11 更新）

**可配置化重构主线已全部完成**：

```text
1. V82：12 个新链路开关默认开启（docs/phase-default-on-flyway-switch-result.md）。
2. 阶段 4.8（V83）：全部删除（docs/phase-4-8-implementation-result.md）。
   - RewardService / DropTableParser / 两个 legacy 展示 adapter / 旧 catalog 链 /
     LongTaskCostParser / MapNodeItemDrop 实体与表 / 12 个迁移开关 / 全部 fallback 已删除。
   - 全部模板 reward/cost JSON 列、npc_template.drop_table_json、reward_record.reward_json、
     player_long_task 快照列已删除（V83）。
3. effect_json 实际执行迁移（V84，docs/phase-effect-json-execution-migration-result.md）：
   - ItemEffectExecutionService（usableEffects / equipmentEffect / preview）替代两个旧解析器。
   - InventoryService / PlayerService / ItemPresentationService 切执行服务。
   - SkillManualProvisioningService 写 effect_rule 停写 effect_json。
   - 6 个 DTO + 前端切 effectPreview，删除 LegacyItemEffectAdapter / LegacyItemRelationJsonParser。
   - item_template.effect_json 已删除（V84），battleSupply 与防御性补漏回填完成。
4. 验证：mvn test 642/0/0；npm run build 通过；V84 已在验证库执行（schema=84）；
   effect_rule 覆盖率 177 条（EQUIPMENT 30 / SKILL_MANUAL 126 / USABLE_ITEM 21）；
   后端启动无错误，日志无 legacy 引用残留。

【主线闭环】：奖励/成本/掉落/物品效果均由规则表驱动，game_config 承载全部调参开关。
```

## 二、剩余独立小项

```text
1. facility_template.effect_json 实际执行迁移（设施修养加成等，类似 effect 迁移路径）。
2. 秘境步骤结构化（drop_table_json 步骤结构切规则表，与掉落规则联动）。
3. SKILL_MANUAL 玩家入口确认（drop_rule 已就绪，补玩家侧采集/购买/奖励入口）。
按需推进，优先级较低。老规矩：先写阶段计划入 docs，执行后写结果文档。
```

## 三、环境信息

```text
项目目录：/home/code/workspace/xiuxian-web
MySQL 容器：xiuxian-mysql-test，端口 3307，root 密码 xiuxian_it_root_password
验证库：xiuxian_game_phase47j_v81（schema version = 83）
V83 执行前备份：/tmp/xiuxian_game_phase47j_v81_pre_v83_backup.sql.gz
Redis 容器：xiuxian-redis-it-run，端口 6380
后端观察端口：18080（交接时已空闲）
项目没有 backend/./mvnw，使用 mvn
12 个迁移开关已不存在（V83 删除），不要再检查/恢复它们。
```

启动后端命令：

```bash
cd backend
MYSQL_HOST=127.0.0.1 MYSQL_PORT=3307 MYSQL_DATABASE=xiuxian_game_phase47j_v81 \
MYSQL_USERNAME=root MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 REDIS_PORT=6380 REDIS_DATABASE=12 \
JWT_SECRET=0123456789abcdef0123456789abcdef SERVER_PORT=18080 \
mvn spring-boot:run
```

## 四、环境坑位（务必注意）

```text
1. JVM/宿主机为 UTC，MySQL 容器 NOW() 为 UTC+8。SQL 修改时间字段做验证必须用
   UTC_TIMESTAMP()，用 NOW() 会差 8 小时。
2. MySQL 8.4 默认排序规则 utf8mb4_0900_ai_ci 与业务表 utf8mb4_unicode_ci 不一致：
   Flyway 里 JSON_TABLE 输出列与业务列比较必须显式 COLLATE utf8mb4_unicode_ci
   （V83 首次执行即栽在这里）。
3. 烟测：长期任务 start 需先插 player_facility（如 CAVE_DWELLING）；
   战斗烟测给玩家 UPDATE player SET attack=99999 一击完成（技能有冷却且无普攻）；
   探活用 POST 空 body 收 400，别用 GET 打 POST 接口（刷 500 污染日志）。
4. 工作区有大量历史阶段未提交改动；diff 检查需与会话起始 git status 对比。
5. docs/sql 下 4.7 时代的覆盖率/审计 SQL 引用了已删除的列，不再可执行（历史文档保留）。
```

## 五、禁止范围说明

原 7 文件禁止清单中 RewardService.java 与 ItemCatalogResponse.java 已在 4.8 删除，
清单失效。后续阶段按各自计划文档定义允许/禁止范围。
