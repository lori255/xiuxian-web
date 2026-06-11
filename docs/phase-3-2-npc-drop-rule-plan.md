# 阶段 3.2：NPC 掉落 drop_rule/drop_rule_item 最终执行清单

日期：2026-06-10

状态：待确认，不执行代码修改。

前提：

- 项目使用 MySQL 8。
- Flyway SQL 允许使用 `JSON_TABLE`。
- 本阶段只迁移 NPC 掉落“来源展示”权威数据源，不切换战斗掉落执行。

## 一、阶段 3.2 目标

阶段 3.2 只做：

```text
新增 drop_rule / drop_rule_item 表，只迁移 NPC/怪物掉落来源展示。
```

本阶段将：

```text
GET /api/items/{code}/detail
```

中的 NPC 掉落来源读取顺序改为：

```text
DropRuleSourceProvider
-> 如果存在 enabled drop_rule/drop_rule_item，使用新表
-> 如果不存在，回退 LegacyNpcDropSourceAdapter
```

范围限定：

- 只使用 `owner_type = NPC`。
- 当前怪物也存储在 `npc_template`，不新增 `MONSTER` owner_type。
- 只切换物品来源展示。
- 不修改战斗实际掉落。
- 不删除旧 JSON。

## 二、当前 NPC 掉落 JSON 结构分析

已抽样确认 `npc_template.drop_table_json` 主要来自：

- `V1__release_baseline.sql`
- `V32__monster_level_ladder.sql`
- `V15__world_boss_battle_rooms.sql`
- `V34__world_boss_rotation_and_route_unlock.sql`

典型结构：

```sql
JSON_ARRAY(
  JSON_OBJECT('item', 'spirit_stone', 'min', 5, 'max', 15),
  JSON_OBJECT('item', 'wolf_fang', 'chance', 0.25),
  JSON_OBJECT('item', 'IRONWOOD_SWORD', 'chance', 0.12)
)
```

```sql
JSON_ARRAY(
  JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.28),
  JSON_OBJECT('item', 'CORE_TREAD_BOOTS', 'chance', 0.06),
  JSON_OBJECT('item', 'CORE_REVIVE_PILL', 'chance', 0.08)
)
```

字段含义：

| 旧字段 | 含义 | 迁移方式 |
|---|---|---|
| `item` | 物品、货币或旧别名 code | 规范化为 `target_code` |
| `chance` | 独立掉落概率，0 到 1 | `probability` |
| `quantity` | 固定数量 | `quantity_min = quantity_max = quantity` |
| `min` | 数量下限 | `quantity_min` |
| `max` | 数量上限 | `quantity_max` |

特殊情况：

- `spirit_stone` 迁移为 `target_type = CURRENCY`、`target_code = SPIRIT_STONE`、`target_id = NULL`。
- 能匹配到启用 `item_template` 的目标迁移为 `target_type = ITEM`。
- 无法匹配 `item_template` 的非灵石 code 暂按 `target_type = ITEM`、`target_id = NULL`、`target_code = UPPER(raw)` 保留，后续校验处理。
- 世界 Boss 战斗用 `npc_template` 当前 `drop_table_json = JSON_ARRAY()`，本阶段不会迁移贡献奖励。

## 三、drop_rule/drop_rule_item 表设计

### 3.1 drop_rule

字段：

```text
id
owner_type
owner_id
owner_code
name
drop_mode
roll_count_min
roll_count_max
condition_rule_group_id
priority
enabled
created_at
updated_at
```

建议 DDL 语义：

```sql
CREATE TABLE drop_rule (
  id BIGINT NOT NULL PRIMARY KEY,
  owner_type VARCHAR(32) NOT NULL,
  owner_id BIGINT NOT NULL,
  owner_code VARCHAR(128) NOT NULL,
  name VARCHAR(128) NOT NULL,
  drop_mode VARCHAR(32) NOT NULL DEFAULT 'INDEPENDENT',
  roll_count_min INT NOT NULL DEFAULT 1,
  roll_count_max INT NOT NULL DEFAULT 1,
  condition_rule_group_id BIGINT NULL,
  priority INT NOT NULL DEFAULT 100,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_drop_rule_owner_default (owner_type, owner_id, name),
  KEY idx_drop_rule_owner (owner_type, owner_id, enabled),
  KEY idx_drop_rule_owner_code (owner_type, owner_code, enabled),
  KEY idx_drop_rule_enabled (owner_type, enabled, priority)
);
```

说明：

- 不使用 `CREATE TABLE IF NOT EXISTS`。
- 如果表已存在，让 Flyway 失败，人工确认结构差异。
- `owner_code` 需要保留，便于跨环境可读、GM 展示、迁移校验。
- `enabled` 是逻辑删除/启停字段。
- `drop_mode` 初始只实际使用 `INDEPENDENT`。
- `condition_rule_group_id` 预留，3.2 不使用。

### 3.2 drop_rule_item

使用通用 target 模型，不把掉落目标写死为 item。

字段：

```text
id
drop_rule_id
target_type
target_id
target_code
probability
weight
quantity_min
quantity_max
guarantee_after
realm_min
realm_max
bind_type
condition_rule_group_id
priority
enabled
created_at
updated_at
```

建议 DDL 语义：

```sql
CREATE TABLE drop_rule_item (
  id BIGINT NOT NULL PRIMARY KEY,
  drop_rule_id BIGINT NOT NULL,
  target_type VARCHAR(32) NOT NULL,
  target_id BIGINT NULL,
  target_code VARCHAR(128) NOT NULL,
  probability DECIMAL(8,6) NOT NULL DEFAULT 1.000000,
  weight INT NOT NULL DEFAULT 0,
  quantity_min INT NOT NULL DEFAULT 1,
  quantity_max INT NOT NULL DEFAULT 1,
  guarantee_after INT NULL,
  realm_min VARCHAR(32) NULL,
  realm_max VARCHAR(32) NULL,
  bind_type VARCHAR(32) NOT NULL DEFAULT 'UNBOUND',
  condition_rule_group_id BIGINT NULL,
  priority INT NOT NULL DEFAULT 100,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_drop_rule_item_rule (drop_rule_id, enabled, priority),
  KEY idx_drop_rule_item_target (target_type, target_code, enabled),
  KEY idx_drop_rule_item_rule_target (drop_rule_id, target_type, target_code, enabled)
);
```

说明：

- 不使用数据库外键，保持现有项目迁移风格，降低部署耦合。
- 不加唯一约束。
- 不加 `UNIQUE(drop_rule_id, target_type, target_code)`，因为未来同一 NPC 对同一目标可能有不同条件、概率、数量范围的多条掉落。
- 重复检查交给 GM 校验或聚合展示层。

target 模型：

```text
target_type = ITEM / CURRENCY / RESOURCE
target_id = ITEM 时对应 item_template.id，其他类型可为空
target_code = 物品 code、货币 code、资源 code
```

示例：

```text
IRONWOOD_SWORD:
target_type = ITEM
target_id = item_template.id
target_code = IRONWOOD_SWORD

spirit_stone:
target_type = CURRENCY
target_id = NULL
target_code = SPIRIT_STONE
```

probability 与 weight：

- `probability` 承接旧 JSON 的 `chance`。
- `weight` 预留给后续权重池模式。
- 3.2 来源展示只使用 `probability`。

quantity 兼容：

- 旧 `quantity` -> `quantity_min = quantity_max = quantity`
- 旧 `min/max` -> `quantity_min/quantity_max`
- 无数量字段 -> `quantity_min = quantity_max = 1`

disabled item 策略：

- 迁移时可保留 `target_code`。
- `DropRuleSourceProvider` 只将 `target_type = ITEM` 且能关联到启用 `item_template` 的记录转换为 `ItemSourceVO`。
- `target_type = CURRENCY` 的灵石保留在规则表，但不作为物品详情来源返回。

## 四、旧 JSON 到新表迁移策略

### 4.1 Flyway 约束

新增正式迁移脚本：

```text
backend/src/main/resources/db/migration/V_next__npc_drop_rule_tables.sql
```

实际版本号按当前最新迁移递增。

要求：

- 使用 `CREATE TABLE drop_rule (...)`。
- 使用 `CREATE TABLE drop_rule_item (...)`。
- 不使用 `CREATE TABLE IF NOT EXISTS`。
- 允许使用 MySQL 8 `JSON_TABLE`。
- 回填不覆盖人工调整过的新表数据。

### 4.2 回填原则

回填是初始化新表，不是强制同步旧 JSON。

策略：

1. 只为还没有 NPC drop_rule 的 NPC 创建默认规则。
2. 只插入还不存在的默认 `drop_rule_item`。
3. 不使用大范围 `ON DUPLICATE KEY UPDATE`。
4. 不覆盖人工调整过的新表数据。

### 4.3 建议 SQL 轮廓

创建默认 rule：

```sql
INSERT INTO drop_rule (...)
SELECT ...
FROM npc_template npc
WHERE JSON_LENGTH(npc.drop_table_json) > 0
  AND NOT EXISTS (
    SELECT 1
    FROM drop_rule existing
    WHERE existing.owner_type = 'NPC'
      AND existing.owner_id = npc.id
      AND existing.name = CONCAT(npc.name, '掉落')
  );
```

回填 item：

```sql
INSERT INTO drop_rule_item (...)
SELECT ...
FROM npc_template npc
JOIN drop_rule rule
  ON rule.owner_type = 'NPC'
 AND rule.owner_id = npc.id
JOIN JSON_TABLE(npc.drop_table_json, '$[*]' COLUMNS (...)) jt
LEFT JOIN item_template item
  ON item.code = UPPER(jt.raw_item)
WHERE NOT EXISTS (
  SELECT 1
  FROM drop_rule_item existing
  WHERE existing.drop_rule_id = rule.id
    AND existing.target_type = resolved_target_type
    AND existing.target_code = resolved_target_code
    AND existing.probability = resolved_probability
    AND existing.quantity_min = resolved_quantity_min
    AND existing.quantity_max = resolved_quantity_max
);
```

说明：

- 这里不靠唯一约束去重。
- `NOT EXISTS` 只避免重复插入同一默认迁移项。
- 如果人工后续加了同目标但不同条件/概率/数量的条目，不应被覆盖。

### 4.4 字段映射

| 旧 JSON / NPC | 新字段 |
|---|---|
| `npc.id` | `drop_rule.owner_id` |
| `npc.code` | `drop_rule.owner_code` |
| `CONCAT(npc.name, '掉落')` | `drop_rule.name` |
| 固定 `NPC` | `drop_rule.owner_type` |
| 固定 `INDEPENDENT` | `drop_rule.drop_mode` |
| `item = spirit_stone` | `target_type = CURRENCY`, `target_code = SPIRIT_STONE`, `target_id = NULL` |
| `item` 匹配启用 `item_template` | `target_type = ITEM`, `target_id = item_template.id`, `target_code = item_template.code` |
| `item` 未匹配模板 | `target_type = ITEM`, `target_id = NULL`, `target_code = UPPER(item)` |
| `chance` | `probability` |
| `quantity` | `quantity_min = quantity_max = quantity` |
| `min/max` | `quantity_min/quantity_max` |
| 无数量 | `quantity_min = quantity_max = 1` |

### 4.5 无法迁移记录方式

本阶段不新增迁移审计表。

用校验 SQL 暴露未匹配目标：

```sql
SELECT target_code
FROM drop_rule_item
WHERE target_type = 'ITEM'
  AND target_id IS NULL
  AND enabled = 1;
```

后续处理：

- 补 `item_alias`
- 修正旧 JSON
- 或补充 `item_template`

## 五、后端新增/修改文件清单

### 5.1 新增 Flyway

```text
backend/src/main/resources/db/migration/V_next__npc_drop_rule_tables.sql
```

### 5.2 新增 Entity

```text
backend/src/main/java/com/xiuxian/game/drop/entity/DropRule.java
backend/src/main/java/com/xiuxian/game/drop/entity/DropRuleItem.java
```

字段与表设计一致。

### 5.3 新增 Mapper

```text
backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleMapper.java
backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleItemMapper.java
```

建议 `DropRuleItemMapper` 增加：

```text
selectEnabledNpcItemSourcesByItemCode(String itemCode)
```

返回：

- rule id
- owner id
- owner code
- NPC code/name
- target code
- probability
- quantity_min/max

只查询：

```text
drop_rule.owner_type = NPC
drop_rule.enabled = 1
drop_rule_item.enabled = 1
drop_rule_item.target_type = ITEM
item_template.enabled = 1
```

### 5.4 新增 Service / Provider

```text
backend/src/main/java/com/xiuxian/game/drop/service/DropRuleService.java
backend/src/main/java/com/xiuxian/game/drop/source/DropRuleSourceProvider.java
```

职责：

- `DropRuleService`：判断某 item 是否存在新表 NPC 来源、提供基础查询。
- `DropRuleSourceProvider`：把新表数据转换为 `ItemSourceVO`。

### 5.5 修改

```text
backend/src/main/java/com/xiuxian/game/inventory/source/ItemSourceAggregationService.java
```

修改：

- 注入 `DropRuleSourceProvider`。
- NPC 来源先读 `DropRuleSourceProvider`。
- 若返回非空，则不调用 `LegacyNpcDropSourceAdapter`。
- 若返回空，则调用 legacy adapter。
- 其他 provider 不变。

### 5.6 测试

新增：

```text
backend/src/test/java/com/xiuxian/game/drop/source/DropRuleSourceProviderTest.java
backend/src/test/java/com/xiuxian/game/inventory/source/ItemSourceAggregationServiceTest.java
```

测试点：

- 新表有 ITEM 数据时返回 `derivedFrom = DROP_RULE`。
- 新表 CURRENCY 数据不作为物品详情来源返回。
- 新表无该 item 数据时回退 `LEGACY_NPC_DROP`。
- 新表有该 item 数据时不混合 legacy NPC 来源。
- `ItemSourceVO` 对外字段不变。

## 六、来源读取切换策略

新策略：

```text
List<ItemSourceVO> dropRuleSources = dropRuleSourceProvider.npcDropSourcesFor(item)
if dropRuleSources is not empty:
    use dropRuleSources
else:
    use legacyNpcDropSourceAdapter.sourcesFor(item.code)
```

对外保持：

- `sourceType = NPC_DROP`
- `sourceTypeName = 怪物掉落`
- `route = /world?intent=ENCOUNTER`
- `actionText = 前往挑战`

`derivedFrom`：

- 新表：`DROP_RULE`
- legacy：`LEGACY_NPC_DROP`

前端无需修改。

## 七、不修改范围

阶段 3.2 不修改：

- `BattleEngine`
- `RewardService`
- 战斗实际掉落执行
- `npc_template.drop_table_json` 删除逻辑
- `LegacyNpcDropSourceAdapter` 删除逻辑
- `map_node_item_drop`
- 秘境掉落
- 世界 Boss 掉落
- 任务奖励
- `reward_rule`
- `condition_rule`
- `cost_rule`
- `effect_rule`
- `/api/items/catalog`
- `ItemCatalogResponse`
- 前端页面

## 八、验证方式

### 8.1 Flyway 验证

新环境：

- Flyway 能创建 `drop_rule`、`drop_rule_item`。
- 脚本不使用 `IF NOT EXISTS`。
- 脚本使用 `JSON_TABLE` 回填 NPC 掉落。

### 8.2 数据验证 SQL

```sql
SELECT COUNT(*) FROM drop_rule WHERE owner_type = 'NPC';
SELECT COUNT(*) FROM drop_rule_item;
```

未匹配物品：

```sql
SELECT target_code
FROM drop_rule_item
WHERE target_type = 'ITEM'
  AND target_id IS NULL
  AND enabled = 1;
```

确认灵石迁移为货币：

```sql
SELECT *
FROM drop_rule_item
WHERE target_type = 'CURRENCY'
  AND target_code = 'SPIRIT_STONE';
```

### 8.3 接口验证

查询 NPC 掉落物品：

```bash
curl -H "Authorization: Bearer <token>" http://localhost:<port>/api/items/IRONWOOD_SWORD/detail
```

预期：

- sources 中存在 `sourceType = NPC_DROP`
- `derivedFrom = DROP_RULE`

禁用对应新规则后：

- 同一接口回退 `derivedFrom = LEGACY_NPC_DROP`

### 8.4 自动化验证

必须执行：

```bash
cd backend
mvn -q test
```

```bash
cd frontend
npm run build
```

前端本阶段不修改，也必须 build 确认未破坏契约。

## 九、风险点

| 风险 | 等级 | 控制方式 |
|---|---|---|
| JSON_TABLE 路径或类型定义写错导致 Flyway 失败 | 中 | 先在本地 MySQL 验证 SELECT，再写正式迁移 |
| 旧 item code 大小写/别名不一致 | 中高 | UPPER 规范化；后续结合 `item_alias`；未匹配项用校验 SQL 暴露 |
| 货币被当作物品来源展示 | 中 | Provider 只返回 `target_type = ITEM` 且 join 启用 `item_template` |
| 新表与 legacy 重复展示 | 中 | 新表有该 item NPC 来源时不混合 legacy NPC 来源 |
| 误影响战斗掉落 | 高 | 不改 `BattleEngine`、`RewardService`、旧 drop parser |
| 回填覆盖人工规则 | 高 | 不使用大范围 `ON DUPLICATE KEY UPDATE`；使用 `NOT EXISTS` 插入缺失默认数据 |

## 十、完成后进入下一阶段的条件

阶段 3.2 完成条件：

- `drop_rule`、`drop_rule_item` 创建成功。
- NPC 掉落 JSON 已初始化到新表。
- `drop_rule_item` 使用 target 模型。
- `/api/items/{code}/detail` 的 NPC 来源优先来自 `DROP_RULE`。
- 新表无数据时能回退 `LEGACY_NPC_DROP`。
- `target_type = CURRENCY` 不进入物品详情来源。
- 不改战斗掉落执行。
- 不改 `/api/items/catalog` 和 `ItemCatalogResponse`。
- 后端测试通过。
- 前端 build 通过。
- docs 记录实现结果和验证证据。

下一阶段：

```text
3.3：地图节点掉落迁移到 drop_rule
```

