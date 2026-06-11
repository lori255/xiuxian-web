# 阶段 3.4 实现结果：DropService 统一掉落计算内核

## 本次修改文件

新增：

- `backend/src/main/java/com/xiuxian/game/drop/model/DropRollContext.java`
- `backend/src/main/java/com/xiuxian/game/drop/model/DropRollResult.java`
- `backend/src/main/java/com/xiuxian/game/drop/model/DropRollItemResult.java`
- `backend/src/main/java/com/xiuxian/game/drop/model/DropRuleMode.java`
- `backend/src/main/java/com/xiuxian/game/drop/random/DropRandomSource.java`
- `backend/src/main/java/com/xiuxian/game/drop/random/DefaultDropRandomSource.java`
- `backend/src/main/java/com/xiuxian/game/drop/service/DropService.java`
- `backend/src/test/java/com/xiuxian/game/drop/service/DropServiceTest.java`

修改：

- `backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleMapper.java`
  - 新增 `selectEnabledRulesByOwner(ownerType, ownerId)`，只读查询 enabled drop_rule。
- `backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleItemMapper.java`
  - 新增 `selectEnabledItemsByRuleId(dropRuleId)`，只读查询 enabled drop_rule_item。

未新增：

- 未新增 Flyway。
- 未新增 Controller。
- 未新增 HTTP 接口。
- 未修改前端。

## DropService 边界

新增：

```text
DropService.roll(ownerType, ownerId, DropRollContext context): DropRollResult
```

职责：

- 从 `drop_rule/drop_rule_item` 读取启用规则和启用条目。
- 按 `drop_mode` 计算掉落结果。
- 返回 `DropRollResult`。

明确不做：

- 不修改数据库。
- 不发放奖励。
- 不写 `reward_record`。
- 不接入玩家背包。
- 不调用 `RewardService`。
- 不读取 `npc_template.drop_table_json`。
- 不读取 `map_node_item_drop`。
- 不做 legacy fallback。
- 不替换战斗、地图、探索任意实际掉落执行。

无 enabled `drop_rule` 时：

```text
返回空 DropRollResult
不回退旧 JSON / 旧表
```

## DropRollResult 结构

当前结构：

```text
DropRollResult
- ownerType
- ownerId
- ownerCode
- rewards
- empty()
```

奖励项结构：

```text
DropRollItemResult
- targetType
- targetId
- targetCode
- quantity
- bindType
- sourceRuleId
- sourceRuleItemId
- sourceDropMode
```

调整点：

- 顶层不保存单个 `dropRuleId/dropMode`，避免多条 enabled rule 时语义错误。
- 每条奖励通过 `sourceRuleId/sourceRuleItemId/sourceDropMode` 追溯来源。
- 字段名使用 `rewards`，不使用 `items`，因为 `target_type` 支持 `ITEM/CURRENCY`。

## drop_mode 处理策略

支持：

```text
INDEPENDENT
WEIGHTED
```

处理规则：

- `null` 或空字符串：默认 `INDEPENDENT`。
- 非法 `drop_mode`：记录 warning，跳过该 rule。
- 单条非法 rule 不影响同 owner 下其他合法 rule。

测试中的 warning：

```text
Skipping drop rule with illegal drop_mode: ruleId=101, ownerType=NPC, ownerId=3001, dropMode=UNKNOWN_MODE
```

## INDEPENDENT 实现说明

用于 NPC 掉落。

规则：

- 每个 enabled `drop_rule_item` 独立判定。
- `probability = null` 按 `1` 处理。
- `probability <= 0` 不掉。
- `probability >= 1` 必掉。
- `0 < probability < 1` 时使用注入随机源 `nextDouble()` 判定。
- 命中后数量从 `quantity_min ~ quantity_max` 随机。
- `quantity_max < quantity_min` 时按 `quantity_min`。
- `weight` 不参与 INDEPENDENT。
- `target_type = ITEM/CURRENCY` 都可进入结果，但不发放。

## WEIGHTED 实现说明

用于 MAP_NODE 掉落。

阶段 3.4 最小规则：

- `roll_count_min/roll_count_max` 决定抽取次数。
- 缺失或非法的 roll count 使用安全默认：
  - min 默认 1
  - max 小于 min 时按 min
- 每次从 `weight > 0` 的 enabled 条目中加权抽取 1 个。
- 当前允许重复抽取。
- `probability` 不参与 WEIGHTED。
- 所有 weight 无效时返回空。
- 命中后数量从 `quantity_min ~ quantity_max` 随机。

权重抽取：

```text
totalWeight = sum(weight > 0)
ticket = random.nextIntInclusive(1, totalWeight)
按条目顺序累加 weight，累加值 >= ticket 的条目命中
```

## 随机源实现

新增：

```text
DropRandomSource
- nextDouble()
- nextIntInclusive(min, max)
```

生产实现：

```text
DefaultDropRandomSource
- 内部集中使用 SecureRandom
```

测试实现：

```text
DropServiceTest.FixedDropRandomSource
- 固定 double 队列
- 固定 int 队列
```

目的：

- 业务代码不散落 `new Random()`。
- 单元测试不依赖不稳定概率。
- 后续可按运行环境替换随机源。

## 测试覆盖

新增 `DropServiceTest`，覆盖 12 项：

```text
1. INDEPENDENT：probability = 1 必掉
2. INDEPENDENT：probability = 0 不掉
3. INDEPENDENT：固定随机源概率结果可预测
4. INDEPENDENT：quantity_min/max 生效
5. WEIGHTED：只从 weight > 0 中抽取
6. WEIGHTED：固定随机源抽取结果可预测
7. disabled drop_rule 不参与
8. disabled drop_rule_item 不参与
9. target_type = CURRENCY 能进入 DropRollResult
10. 没有 drop_rule 时返回空结果
11. 非法 drop_mode 跳过该 rule，不影响其他合法 rule
12. quantity_max < quantity_min 时按 quantity_min
```

TDD 红灯：

```text
mvn -q -Dtest=DropServiceTest test
失败原因：drop.model、drop.random、DropService 尚不存在
```

绿灯：

```text
mvn -q -Dtest=DropServiceTest test
通过
```

关联回归：

```text
mvn -q -Dtest=DropServiceTest,DropRuleSourceProviderTest,ItemSourceAggregationServiceTest test
通过
```

## 禁止范围是否有 diff

检查命令：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/InventoryService.java \
  backend/src/main/java/com/xiuxian/game/inventory/source/LegacyNpcDropSourceAdapter.java \
  backend/src/main/java/com/xiuxian/game/inventory/source/MapNodeDropRelationProvider.java \
  frontend/src/views/ItemCodexView.vue \
  backend/src/main/resources/db/migration/V63__npc_drop_rule_tables.sql \
  backend/src/main/resources/db/migration/V64__map_node_drop_rule_backfill.sql
```

结果：

```text
输出为空
```

说明：

- 3.4 没有修改 `BattleEngine`、`RewardService`、实际掉落执行、旧 adapter/provider、旧 catalog 接口、前端页面或 Flyway。
- 工作区中 `V63/V64` 仍为阶段 3.2/3.3 产生的未跟踪文件，不是 3.4 新增。

## 验证命令和结果

后端完整测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 567, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

前端构建：

```bash
cd frontend
npm run build
```

结果：

```text
vue-tsc --noEmit && vite build
✓ built in 1.81s
```

## 未完成事项

- `DropService` 尚未接入 `BattleEngine`。
- `DropService` 尚未接入地图/探索实际掉落。
- `DropService` 尚未接入 `RewardService`。
- `DropService` 不写 `reward_record`。
- `DropService` 不发放到玩家背包。
- `preview()` 未实现，阶段 3.4 按用户要求优先收敛到 `roll()`。
- `condition_rule_group_id` 暂不生效。
- `realm_min/realm_max` 暂不生效。
- MAP_NODE 的 `GATHER/SKILL_MANUAL` 语义仍未结构化，不能直接切换地图实际掉落执行。

## 下一阶段建议

建议下一阶段先补齐掉落通道语义，而不是直接切业务执行：

```text
3.5：drop_channel/drop_type 建模方案，承载 MAP_NODE 的 GATHER/SKILL_MANUAL
```

之后再进入执行链路切换：

```text
3.6：NPC 战斗掉落执行切换到 DropService
3.7：地图节点掉落执行切换到 DropService
```

切换执行链路前必须先确认：

- 新模型能完整表达旧执行语义。
- RewardService 消费 `DropRollResult` 的契约已设计。
- 旧 JSON/旧表 fallback 删除条件明确。
- 有可回滚迁移和线上数据验证方案。
