# 阶段 3.2 实现结果：NPC 掉落 drop_rule / drop_rule_item

## 本次修改文件

- `backend/src/main/resources/db/migration/V63__npc_drop_rule_tables.sql`
- `backend/src/main/java/com/xiuxian/game/drop/entity/DropRule.java`
- `backend/src/main/java/com/xiuxian/game/drop/entity/DropRuleItem.java`
- `backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleMapper.java`
- `backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleItemMapper.java`
- `backend/src/main/java/com/xiuxian/game/drop/service/DropRuleService.java`
- `backend/src/main/java/com/xiuxian/game/drop/source/DropRuleSourceProvider.java`
- `backend/src/main/java/com/xiuxian/game/inventory/source/ItemSourceAggregationService.java`
- `backend/src/test/java/com/xiuxian/game/drop/source/DropRuleSourceProviderTest.java`
- `backend/src/test/java/com/xiuxian/game/inventory/source/ItemSourceAggregationServiceTest.java`

## 新增 Flyway 脚本版本号

- `V63__npc_drop_rule_tables.sql`

## DDL 说明

### `drop_rule`

- 主键：`id BIGINT PRIMARY KEY`
- ID 风格：沿用项目现有配置/关系表风格，由 Flyway 回填使用高位段 ID，不使用 `AUTO_INCREMENT`
- 核心字段：
  - `owner_type`：本阶段只写入 `NPC`
  - `owner_id`：对应 `npc_template.id`
  - `owner_code`：迁移期和管理端展示用
  - `drop_mode`：本阶段默认 `INDEPENDENT`
  - `roll_count_min` / `roll_count_max`：默认 `1`
  - `condition_rule_group_id`：预留给后续 `condition_rule`
  - `priority` / `enabled`
- 索引：
  - `idx_drop_rule_owner (owner_type, owner_id, enabled)`
  - `idx_drop_rule_owner_code (owner_type, owner_code, enabled)`
  - `idx_drop_rule_enabled (enabled, priority)`
- 未设置唯一约束：避免限制后续同一 NPC 多规则、多条件规则配置。

### `drop_rule_item`

- 主键：`id BIGINT PRIMARY KEY`
- 外键：`drop_rule_id -> drop_rule.id ON DELETE CASCADE`
- 目标模型：
  - `target_type = ITEM / CURRENCY / RESOURCE`
  - `target_id`：`ITEM` 时可对应 `item_template.id`，迁移期允许为空
  - `target_code`：物品、货币或资源 code
- 掉落参数：
  - `probability`：独立概率，兼容旧 JSON `chance`
  - `weight`：权重池预留，本阶段不回填
  - `quantity_min` / `quantity_max`：兼容旧 JSON `quantity`、`min`、`max`
  - `guarantee_after` / `realm_min` / `realm_max` / `bind_type` / `condition_rule_group_id`：后续规则化预留
- 索引：
  - `idx_drop_rule_item_rule (drop_rule_id, enabled, priority)`
  - `idx_drop_rule_item_target (target_type, target_code, enabled)`
  - `idx_drop_rule_item_rule_target (drop_rule_id, target_type, target_code, enabled)`
- 未设置 `UNIQUE(drop_rule_id, target_type, target_code)`：允许未来同一目标在不同条件、概率、数量范围下配置多条掉落。

## JSON_TABLE 回填逻辑说明

- 数据源：`npc_template.drop_table_json`
- 旧 JSON 支持字段：
  - `item`
  - `chance`
  - `quantity`
  - `min`
  - `max`
- 规则初始化：
  - 只对 `drop_table_json` 有效且非空的 NPC 创建默认 `drop_rule`
  - 只在该 NPC 当前没有 `owner_type = NPC` 的 `drop_rule` 时创建
  - 不使用 `ON DUPLICATE KEY UPDATE`，不覆盖人工维护数据
- 掉落项初始化：
  - `raw_item` 先 `UPPER(raw_item)`
  - `spirit_stone` 特殊迁移为 `target_type = CURRENCY`、`target_code = SPIRIT_STONE`、`target_id = NULL`
  - 其他目标迁移为 `target_type = ITEM`
  - 普通物品优先通过 `item_template.code = UPPER(raw_item)` 匹配 `target_id`
  - 不能匹配时保留 `target_id = NULL`、`target_code = UPPER(raw_item)`
  - 使用 `NOT EXISTS` 跳过已存在的同规则、同目标、同概率、同数量范围记录
- 容错：
  - `JSON_TABLE` 输入使用 `CASE WHEN JSON_VALID(...) THEN ... ELSE JSON_ARRAY() END`
  - 无效 JSON 不参与回填，不阻断迁移脚本执行

## 是否检查 id 生成风格

已检查。

- 现有关系表/配置表主要使用 `id BIGINT PRIMARY KEY`
- MyBatis-Plus 全局配置为 `id-type: assign_id`
- 既有关系迁移使用高位段 ID，例如：
  - `V50__npc_skill_relation.sql`：`5000000000000000000 + ROW_NUMBER()`
  - `V51__recipe_input_output_relation.sql`：`5100000000000000000` / `5200000000000000000`
  - `V52__map_node_tags_relation.sql`：`5300000000000000000` / `5400000000000000000`
- 本次使用：
  - `drop_rule`：`6300000000000000000 + ROW_NUMBER()`
  - `drop_rule_item`：`6310000000000000000 + ROW_NUMBER()`

## 来源读取顺序

`GET /api/items/{code}/detail` 的 NPC 掉落来源读取顺序调整为：

1. `DropRuleSourceProvider`
   - 查询 `drop_rule.owner_type = 'NPC'`
   - 查询 `drop_rule.enabled = 1`
   - 查询 `drop_rule_item.enabled = 1`
   - 查询 `drop_rule_item.target_type = 'ITEM'`
   - 查询 `drop_rule_item.target_code = 当前 item.code`
   - Join `item_template` 校验目标物品存在且启用
   - 返回 `ItemSourceVO.derivedFrom = DROP_RULE`
2. 如果新表没有 ITEM 来源，则回退 `LegacyNpcDropSourceAdapter`
   - 返回 `ItemSourceVO.derivedFrom = LEGACY_NPC_DROP`

说明：

- `target_type = CURRENCY` 的灵石掉落可以保留在 `drop_rule_item`，但不会返回到物品详情来源。
- 对外 `ItemSourceVO` 结构未变，前端无需修改。

## 验证命令和结果

已执行：

```bash
cd backend && mvn -q -Dtest=ItemSourceAggregationServiceTest,DropRuleSourceProviderTest test
```

结果：退出码 `0`。

已执行：

```bash
cd backend && mvn -q test
```

结果：退出码 `0`。日志中 `GlobalExceptionHandlerTest` 会打印一段 `raw database error` 异常栈，这是既有异常处理测试主动触发的场景，不是本阶段新增失败。

已执行：

```bash
cd frontend && npm run build
```

结果：退出码 `0`。

## 真实 MySQL / Flyway 验证结果

### 版本号检查

已执行：

```bash
ls backend/src/main/resources/db/migration | sort | tail -30
```

源码迁移目录中未发现其他 `V63__*.sql`，当前只有：

- `V63__npc_drop_rule_tables.sql`

首次 `mvn spring-boot:run` 时，`backend/target/classes/db/migration` 中残留了旧构建产物 `V63__admin_config_publish_flow.sql`，导致 Flyway 报 “Found more than one migration with version 63”。已执行 `cd backend && mvn clean` 清理旧 target 产物后重新启动。

### Flyway 执行

已执行：

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=1695
```

结果：

- 连接数据库：`jdbc:mysql://192.168.1.228:3306/xiuxian_web_test`
- Flyway 日志显示：`Migrating schema xiuxian_web_test to version "63 - npc drop rule tables"`
- Flyway 日志显示：`Successfully applied 63 migrations to schema xiuxian_web_test, now at version v63`
- 后端启动成功：Tomcat started on port `1695`

说明：该数据库报告为 `MySQL 9.6`，不是预期的 MySQL 8；`JSON_TABLE` 和本迁移已在该真实测试库成功执行。随后已在本机 `mysql:8.4.9` 容器中创建临时库 `xiuxian_flyway_v63_verify` 并重复执行 Flyway 验证。

### 严格 MySQL 8.4 验证

MySQL 版本：

```text
mysql  Ver 8.4.9 for Linux on x86_64 (MySQL Community Server - GPL)
```

临时验证库：

```text
xiuxian_flyway_v63_verify
```

启动命令：

```bash
cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_flyway_v63_verify \
MYSQL_USERNAME=xiuxian_it \
MYSQL_PASSWORD=xiuxian_it_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_DATABASE=0 \
REDIS_PASSWORD= \
JWT_SECRET=P5jC0xWxp3igoEPnwL9XcetkuqckhqoV0H/65FdVGKU= \
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=1696
```

结果：

- Flyway 日志显示：`Database: jdbc:mysql://127.0.0.1:3307/xiuxian_flyway_v63_verify (MySQL 8.4)`
- Flyway 日志显示：`Migrating schema xiuxian_flyway_v63_verify to version "63 - npc drop rule tables"`
- Flyway 日志显示：`Successfully applied 63 migrations to schema xiuxian_flyway_v63_verify, now at version v63`
- 后端启动成功：Tomcat started on port `1696`

MySQL 8.4 临时库校验结果与外部测试库一致：

| 项目 | 结果 |
| --- | ---: |
| `drop_rule` 表 | 存在 |
| `drop_rule_item` 表 | 存在 |
| `drop_rule WHERE owner_type = 'NPC'` | 26 |
| `drop_rule_item` | 94 |
| `target_type = CURRENCY` | 26 |
| `target_type = ITEM` | 68 |
| 未匹配 ITEM code | `FOUNDATION_MANUAL_PAGE` |

MySQL 8.4 接口验证：

```bash
curl -s http://localhost:1696/api/items/IRONWOOD_SWORD/detail
```

结果：`sources` 中存在 `sourceType = NPC_DROP` 且 `derivedFrom = DROP_RULE`。

### 数据库校验 SQL

已执行指定 SQL，结果如下。

```sql
SHOW TABLES LIKE 'drop_rule';
```

| Tables_in_xiuxian_web_test (drop_rule) |
| --- |
| drop_rule |

```sql
SHOW TABLES LIKE 'drop_rule_item';
```

| Tables_in_xiuxian_web_test (drop_rule_item) |
| --- |
| drop_rule_item |

```sql
SELECT COUNT(*) FROM drop_rule WHERE owner_type = 'NPC';
```

| count |
| ---: |
| 26 |

```sql
SELECT COUNT(*) FROM drop_rule_item;
```

| count |
| ---: |
| 94 |

```sql
SELECT target_type, COUNT(*)
FROM drop_rule_item
GROUP BY target_type;
```

| target_type | count |
| --- | ---: |
| CURRENCY | 26 |
| ITEM | 68 |

```sql
SELECT target_code
FROM drop_rule_item
WHERE target_type = 'ITEM'
  AND target_id IS NULL
  AND enabled = 1;
```

| target_code |
| --- |
| FOUNDATION_MANUAL_PAGE |

```sql
SELECT *
FROM drop_rule_item
WHERE target_type = 'CURRENCY'
  AND target_code = 'SPIRIT_STONE'
LIMIT 10;
```

返回 10 行，均为：

- `target_type = CURRENCY`
- `target_id = NULL`
- `target_code = SPIRIT_STONE`
- 数量范围按旧 JSON `min/max` 回填，例如 `5-15`、`18-36`、`60-120`

### 接口验证

已执行：

```bash
curl -s -i http://localhost:1695/api/items/IRONWOOD_SWORD/detail
```

结果：HTTP `200`，`sources` 中存在：

- `sourceType = NPC_DROP`
- `sourceCode = WILD_WOLF_DEMON`
- `label = 灰鬃狼妖`
- `detail = 战胜后掉落，概率 12%`
- `derivedFrom = DROP_RULE`

该接口当前未强制要求 token。

### fallback 验证

临时执行：

```sql
UPDATE drop_rule_item
SET enabled = 0
WHERE target_type = 'ITEM'
  AND target_code = 'IRONWOOD_SWORD'
  AND enabled = 1;
```

随后再次调用：

```bash
curl -s http://localhost:1695/api/items/IRONWOOD_SWORD/detail
```

结果：`sources` 中 NPC 掉落来源回退为：

- `sourceType = NPC_DROP`
- `derivedFrom = LEGACY_NPC_DROP`

随后已恢复：

```sql
UPDATE drop_rule_item
SET enabled = 1
WHERE target_type = 'ITEM'
  AND target_code = 'IRONWOOD_SWORD'
  AND enabled = 0;
```

恢复校验：

| id | target_code | enabled |
| ---: | --- | ---: |
| 6310000000000000003 | IRONWOOD_SWORD | 1 |

## 未完成事项

- 未切换战斗实际掉落执行，`BattleEngine` 和 `RewardService` 未修改。
- 未删除 `npc_template.drop_table_json`。
- 未删除 `LegacyNpcDropSourceAdapter`。
- 未迁移 `map_node_item_drop`。
- 未迁移秘境、世界 Boss、任务、成就、长任务奖励。
- 未新增 `reward_rule`、`condition_rule`、`cost_rule`、`effect_rule`。
- 未修改 `/api/items/catalog`、`ItemCatalogResponse`。
- 未修改前端页面。
- 真实 MySQL 8.4 Flyway 验证已完成。

## 下一阶段建议

阶段 3.3 建议继续保持小闭环：

- 将地图节点掉落从 `map_node_item_drop` 迁移到 `drop_rule/drop_rule_item`
- `owner_type = MAP_NODE`
- 仍只切换物品来源展示，不切换探索/节点实际奖励执行
- 新表优先、旧表回退
- 前端接口和 `ItemSourceVO` 保持不变
