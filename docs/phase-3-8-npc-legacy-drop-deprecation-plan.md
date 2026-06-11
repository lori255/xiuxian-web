# 阶段 3.8 执行计划：NPC 旧 JSON 降级与删除准备

## 一、阶段 3.8 目标

阶段 3.8 目标：

```text
把 NPC 旧掉落 JSON 降级为迁移残留，并补齐后续删除前的校验、文档和测试。
```

本阶段不是删除阶段。

阶段 3.8 完成后应达到：

```text
npc_template.drop_table_json 已在代码/文档中标记为 deprecated 迁移残留
LegacyNpcDropSourceAdapter 已标记为 deprecated 迁移期 fallback
BattleRewardResolver 旧 rewardJson fallback 已明确标记删除条件
有 SQL 可校验 NPC drop_rule 是否覆盖旧 drop_table_json
有测试证明新表覆盖时来源展示不依赖 legacy
有文档列出删除旧 JSON / legacy adapter / battle fallback 的前置条件
```

## 二、当前旧逻辑依赖分析

### 来源展示 fallback

文件：

```text
backend/src/main/java/com/xiuxian/game/inventory/source/ItemSourceAggregationService.java
```

当前逻辑：

```text
DropRuleSourceProvider.npcDropSourcesFor(item)
-> 如果有 DROP_RULE 来源，使用新表
-> 如果没有，回退 LegacyNpcDropSourceAdapter.sourcesFor(itemCode)
```

legacy adapter：

```text
backend/src/main/java/com/xiuxian/game/inventory/source/LegacyNpcDropSourceAdapter.java
```

当前读取：

```text
npc_template.drop_table_json
```

当前输出：

```text
ItemSourceVO.derivedFrom = LEGACY_NPC_DROP
```

### 战斗执行 fallback

文件：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
```

当前逻辑：

```text
BattleNpcDropRewardService.grantWithDropRules()
-> Optional<RewardSummary>
-> present：使用新链路
-> empty：使用旧 buildRewardJson() + RewardService.grant()
```

旧构造：

```text
BattleRewardResolver.buildRewardJson()
DropTableParser.parse(npcTemplate.dropTableJson)
RewardService.grant(rewardJson)
```

### 数据库旧字段

旧字段：

```text
npc_template.drop_table_json
```

当前仍不可删除，原因：

```text
drop.npc.enabled 默认 false。
NPC 战斗新链路仍有 fallback。
来源展示仍有 legacy fallback。
尚未完成线上战斗流程验证。
尚未证明所有 NPC 旧 JSON 已被 drop_rule/drop_rule_item 完整覆盖。
```

## 三、本阶段允许做

允许：

```text
给 LegacyNpcDropSourceAdapter 添加 @Deprecated 和删除条件注释
给 BattleRewardResolver.buildRewardJson() 添加 @Deprecated 或迁移说明注释
给 DropTableParser 添加迁移说明注释，但不删除
新增 NPC drop_rule 覆盖率校验 SQL 文档
新增 3.8 删除条件文档
补充 ItemSourceAggregationServiceTest：新表有 NPC 来源时不调用 LegacyNpcDropSourceAdapter
补充 BattleRewardResolverTest：新链路可用时不调用旧 RewardService.grant()
补充 BattleNpcDropRewardServiceTest：drop_rule 存在但本次 roll 为空时仍走新链路，不 fallback 旧 JSON
```

## 四、本阶段禁止做

禁止：

```text
不删除 npc_template.drop_table_json
不删除 LegacyNpcDropSourceAdapter
不删除 DropTableParser
不删除 BattleRewardResolver.buildRewardJson()
不删除 BattleRewardResolver fallback
不把 drop.npc.enabled 默认值改成 true
不修改 BattleEngine
不修改 WorldMapService
不修改地图/探索实际掉落执行
不切换 MAP_NODE 执行
不迁移秘境、世界 Boss、任务、成就、长任务奖励
不新增 reward_rule / cost_rule / condition_rule / effect_rule
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
不新增 Flyway
```

## 五、后端新增/修改文件清单

### 新增文件

```text
docs/phase-3-8-npc-legacy-drop-deprecation-plan.md
docs/phase-3-8-implementation-result.md
docs/sql/phase-3-8-npc-drop-rule-coverage.sql
```

如果当前项目没有 `docs/sql/`，本阶段新增该目录。

### 修改文件

```text
backend/src/main/java/com/xiuxian/game/inventory/source/LegacyNpcDropSourceAdapter.java
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/battle/service/DropTableParser.java
backend/src/test/java/com/xiuxian/game/inventory/source/ItemSourceAggregationServiceTest.java
backend/src/test/java/com/xiuxian/game/battle/service/BattleRewardResolverTest.java
backend/src/test/java/com/xiuxian/game/battle/service/BattleNpcDropRewardServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 六、覆盖率校验 SQL 设计

新增：

```text
docs/sql/phase-3-8-npc-drop-rule-coverage.sql
```

校验目标：

```text
找出旧 npc_template.drop_table_json 中存在、但 drop_rule/drop_rule_item 没覆盖的 NPC 掉落项。
找出旧 JSON 普通 ITEM 无法匹配 item_template 的项。
找出 drop_rule 中 target_id 为空但 target_type=ITEM 的遗留项。
找出仍需要保留 battle fallback 的 NPC。
```

建议 SQL：

```sql
-- 1. 有旧 JSON 但没有 enabled NPC drop_rule 的 NPC
SELECT npc.id, npc.code, npc.name
FROM npc_template npc
WHERE npc.drop_table_json IS NOT NULL
  AND JSON_VALID(npc.drop_table_json)
  AND JSON_LENGTH(npc.drop_table_json) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule dr
      WHERE dr.owner_type = 'NPC'
        AND dr.owner_id = npc.id
        AND dr.enabled = 1
  );

-- 2. 旧 JSON 中非 SPIRIT_STONE 的 item 未被 drop_rule_item 覆盖
WITH legacy_items AS (
    SELECT
        npc.id AS npc_id,
        npc.code AS npc_code,
        UPPER(jt.raw_item) AS item_code
    FROM npc_template npc
    JOIN JSON_TABLE(
        npc.drop_table_json,
        '$[*]' COLUMNS (
            raw_item VARCHAR(128) PATH '$.item'
        )
    ) jt
    WHERE npc.drop_table_json IS NOT NULL
      AND JSON_VALID(npc.drop_table_json)
      AND jt.raw_item IS NOT NULL
      AND UPPER(jt.raw_item) <> 'SPIRIT_STONE'
)
SELECT
    legacy.npc_id,
    legacy.npc_code,
    legacy.item_code AS legacy_item_code
FROM legacy_items legacy
WHERE NOT EXISTS (
    SELECT 1
    FROM drop_rule dr
    JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
    WHERE dr.owner_type = 'NPC'
      AND dr.owner_id = legacy.npc_id
      AND dr.enabled = 1
      AND dri.enabled = 1
      AND dri.target_type = 'ITEM'
      AND dri.target_code = legacy.item_code
);

-- 2b. 旧 JSON 普通 item 无法匹配启用 item_template 的项
WITH legacy_items AS (
    SELECT
        npc.id AS npc_id,
        npc.code AS npc_code,
        UPPER(jt.raw_item) AS item_code
    FROM npc_template npc
    JOIN JSON_TABLE(
        npc.drop_table_json,
        '$[*]' COLUMNS (
            raw_item VARCHAR(128) PATH '$.item'
        )
    ) jt
    WHERE npc.drop_table_json IS NOT NULL
      AND JSON_VALID(npc.drop_table_json)
      AND jt.raw_item IS NOT NULL
      AND UPPER(jt.raw_item) <> 'SPIRIT_STONE'
)
SELECT legacy.npc_id, legacy.npc_code, legacy.item_code
FROM legacy_items legacy
LEFT JOIN item_template item
  ON item.code = legacy.item_code
 AND item.enabled = 1
WHERE item.id IS NULL;

-- 2c. 旧 JSON 中 SPIRIT_STONE 未被 CURRENCY 覆盖
WITH legacy_currency AS (
    SELECT DISTINCT
        npc.id AS npc_id,
        npc.code AS npc_code
    FROM npc_template npc
    JOIN JSON_TABLE(
        npc.drop_table_json,
        '$[*]' COLUMNS (
            raw_item VARCHAR(128) PATH '$.item'
        )
    ) jt
    WHERE npc.drop_table_json IS NOT NULL
      AND JSON_VALID(npc.drop_table_json)
      AND UPPER(jt.raw_item) = 'SPIRIT_STONE'
)
SELECT legacy.npc_id, legacy.npc_code
FROM legacy_currency legacy
WHERE NOT EXISTS (
    SELECT 1
    FROM drop_rule dr
    JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
    WHERE dr.owner_type = 'NPC'
      AND dr.owner_id = legacy.npc_id
      AND dr.enabled = 1
      AND dri.enabled = 1
      AND dri.target_type = 'CURRENCY'
      AND dri.target_code = 'SPIRIT_STONE'
);

-- 3. drop_rule_item 中 ITEM target_id 仍为空的项
SELECT dr.owner_id, dr.owner_code, dri.target_code
FROM drop_rule dr
JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
WHERE dr.owner_type = 'NPC'
  AND dr.enabled = 1
  AND dri.enabled = 1
  AND dri.target_type = 'ITEM'
  AND dri.target_id IS NULL;

-- 4. SPIRIT_STONE 是否已迁移为 CURRENCY
SELECT dr.owner_id, dr.owner_code, COUNT(*) AS spirit_stone_rows
FROM drop_rule dr
JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
WHERE dr.owner_type = 'NPC'
  AND dr.enabled = 1
  AND dri.enabled = 1
  AND dri.target_type = 'CURRENCY'
  AND dri.target_code = 'SPIRIT_STONE'
GROUP BY dr.owner_id, dr.owner_code;
```

实现时需要先在真实 MySQL 上验证 SQL 语法。`JSON_TABLE` 的派生别名写法如不兼容，应拆成 CTE 或直接在 SELECT 中使用 `UPPER(legacy_raw.raw_item)`。

## 七、测试设计

### ItemSourceAggregationServiceTest

补充测试：

```text
drop_rule NPC 来源非空时：
  ItemSourceAggregationService.sourcesFor(item)
  返回 DROP_RULE 来源
  不调用 LegacyNpcDropSourceAdapter.sourcesFor()
```

目的：

```text
证明 NPC 来源展示在新表覆盖时不依赖 legacy。
```

### BattleNpcDropRewardServiceTest

补充测试：

```text
drop.npc.enabled=true
NPC 有 enabled drop_rule
DropService.roll() 返回 empty result
BattleNpcDropRewardService.grantWithDropRules() 仍返回 Optional.of(empty RewardSummary)
不 fallback 旧 JSON
```

目的：

```text
防止“本次未命中掉落”被误判成“新表无规则”。
```

### BattleRewardResolverTest

补充或保留测试：

```text
新链路 Optional.of(summary) 时不调用 RewardService.grant()
新链路 Optional.empty() 时调用旧 RewardService.grant()
```

目的：

```text
明确旧 fallback 仍存在，但只在新链路不可用时使用。
```

## 八、文档标记要求

### LegacyNpcDropSourceAdapter

添加：

```java
/**
 * @deprecated 阶段 3.8 起仅作为 NPC 掉落来源展示的迁移期 fallback。
 * 删除条件：
 * 1. 所有 NPC drop_table_json 已迁移并校验到 drop_rule/drop_rule_item。
 * 2. ItemSourceAggregationService 不再需要 LEGACY_NPC_DROP fallback。
 * 3. NPC 战斗执行默认走 DropService + RewardGrantExecutor。
 * 4. BattleRewardResolver 不再 fallback buildRewardJson()。
 * 5. 线上验证无异常。
 */
@Deprecated(since = "3.8", forRemoval = true)
```

### BattleRewardResolver.buildRewardJson

添加迁移说明：

```java
/**
 * @deprecated NPC 战斗掉落旧 rewardJson fallback。
 * 仅在 drop.npc.enabled=false、新 drop_rule 不存在或新链路异常时临时使用。
 * 删除前必须完成 NPC drop_rule 覆盖校验和线上战斗验证。
 */
@Deprecated(since = "3.8", forRemoval = true)
```

如包内测试仍直接调用，可保留包级可见性。

### DropTableParser

添加类级说明：

```text
仅服务旧 npc_template.drop_table_json fallback。
不要扩展到新的掉落规则体系。
```

## 九、删除条件文档

3.8 结果文档必须列出删除条件：

```text
1. docs/sql/phase-3-8-npc-drop-rule-coverage.sql 校验无缺口。
2. drop.npc.enabled 已在线上默认开启并稳定运行。
3. 真实战斗 reward_record 中新链路记录正常。
4. ItemSourceAggregationService 不再产生 LEGACY_NPC_DROP。
5. BattleRewardResolver fallback 日志连续观察无调用。
6. GM/配置侧不再写 npc_template.drop_table_json。
7. 已有备份和回滚方案。
8. mvn test 通过。
9. npm run build 通过。
10. 线上验证完成。
```

## 十、验证方式

定向测试：

```bash
cd backend
mvn -q -Dtest=ItemSourceAggregationServiceTest,BattleNpcDropRewardServiceTest,BattleRewardResolverTest test
```

后端全量：

```bash
cd backend
mvn test
```

前端构建：

```bash
cd frontend
npm run build
```

SQL 文档验证：

```bash
docker exec xiuxian-mysql-test mysql -uxiuxian_it -pxiuxian_it_password xiuxian_game_phase37 < docs/sql/phase-3-8-npc-drop-rule-coverage.sql
```

禁止范围检查：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

预期：

```text
无输出。
```

## 十一、风险点

### @Deprecated(forRemoval = true) 不是删除许可

3.8 只标记迁移残留。删除仍需后续阶段满足删除条件。

### 覆盖率 SQL 不能替代真实战斗验证

SQL 只能证明配置覆盖，不证明执行链路稳定。真实战斗流程验证仍是删除旧 fallback 的前置条件。

### drop.npc.enabled 默认仍应为 false

3.8 不切默认开关。默认开启应在后续稳定阶段单独处理。

### LegacyNpcDropSourceAdapter 仍可能被调用

只要某个 item 没有 DROP_RULE 来源，来源展示仍会 fallback legacy。3.8 要记录并压缩这个依赖，不直接删除。

## 十二、完成后进入下一阶段的条件

进入 3.9 前必须满足：

```text
3.8 实现结果文档已写入 docs/
LegacyNpcDropSourceAdapter 已标记 deprecated
BattleRewardResolver.buildRewardJson 已标记 deprecated
NPC drop_rule 覆盖率 SQL 已写入 docs/sql/
覆盖率 SQL 在真实 MySQL 8.4 可执行
新增/补充测试通过
mvn test 通过
npm run build 通过
禁止范围 diff 符合计划
```

3.9 才进入：

```text
drop_channel/drop_type 建模
```

不得在 3.8 中提前处理 MAP_NODE drop_type。
