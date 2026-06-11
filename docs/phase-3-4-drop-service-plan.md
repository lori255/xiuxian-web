# 阶段 3.4 执行计划：DropService 统一掉落执行内核

## 一、阶段 3.4 目标

阶段 3.4 只建立统一掉落执行内核：

```text
drop_rule/drop_rule_item
-> DropRollContext
-> DropRollResult
```

本阶段只实现服务、模型、测试和只读 preview 能力，不替换任何现有业务执行链路。

明确目标：

- 新增 `DropService`，根据 `drop_rule/drop_rule_item` 计算掉落结果。
- 新增 `DropRollContext`，承载随机源、玩家/境界等后续扩展上下文。
- 新增 `DropRollResult` / `DropRollItemResult`，作为后续 `RewardService` 可消费但本阶段不接入的结果模型。
- 新增 `DropRuleMode`，先支持 `INDEPENDENT` 和 `WEIGHTED`。
- 支持 `target_type = ITEM / CURRENCY`。
- 支持 `quantity_min / quantity_max`。
- 支持 `probability / weight`。
- 过滤 disabled `drop_rule` 和 disabled `drop_rule_item`。
- 无 enabled `drop_rule` 时返回空结果，不回退旧 JSON。
- legacy fallback 仍只属于来源展示，不进入新 `DropService`。

## 二、DropService 边界

### 新服务职责

```text
DropService
- roll(ownerType, ownerId, DropRollContext context): DropRollResult
- preview(ownerType, ownerId): DropRulePreviewVO
```

`roll` 职责：

- 查询 `owner_type + owner_id` 下 enabled 的 `drop_rule`。
- 查询每条 enabled `drop_rule` 下 enabled 的 `drop_rule_item`。
- 按 `drop_mode` 计算本次掉落结果。
- 返回 `DropRollResult`。

`roll` 明确不做：

- 不修改数据库。
- 不发放奖励。
- 不写 `reward_record`。
- 不依赖玩家背包。
- 不调用 `RewardService`。
- 不读取 `npc_template.drop_table_json`。
- 不读取 `map_node_item_drop`。
- 不做 legacy fallback。

`preview` 职责：

- 只读返回某 owner 下启用规则和条目概览，便于后续 GM/debug 使用。
- 阶段 3.4 不开放 HTTP 接口，先通过 service 测试覆盖。

### 与现有服务的关系

当前已有：

- `DropRule`
- `DropRuleItem`
- `DropRuleMapper`
- `DropRuleItemMapper`
- `DropRuleSourceProvider`
- `DropRuleService`

阶段 3.4 不把执行逻辑塞进 `DropRuleSourceProvider`。`DropRuleSourceProvider` 继续只负责物品来源展示。

`DropRuleService` 当前只暴露 `enabledNpcItemSources`，职责偏来源读取。阶段 3.4 有两种处理方式：

- 保守方案：保留 `DropRuleService` 原职责，不动它；`DropService` 自己通过 Mapper 查询规则和条目。
- 后续清理：阶段 3.5 或 3.6 将 `DropRuleService` 改名或拆分为 `DropRuleQueryService`，避免名字和 `DropService` 混淆。

阶段 3.4 采用保守方案，减少范围。

## 三、drop_mode 规则设计

### DropRuleMode

新增技术枚举：

```java
public enum DropRuleMode {
    INDEPENDENT,
    WEIGHTED;

    public static DropRuleMode from(String value) {
        if (value == null || value.isBlank()) {
            return INDEPENDENT;
        }
        try {
            return DropRuleMode.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            return INDEPENDENT;
        }
    }
}
```

说明：

- 这是执行模式枚举，不是业务配置展示枚举，可以保留在 Java。
- 未识别值阶段 3.4 先按 `INDEPENDENT` 处理，避免配置错误导致执行崩溃。
- 后续 GM 配置校验需要阻止非法 `drop_mode` 发布。

### INDEPENDENT

用于 NPC 掉落。

规则：

- 每个 enabled `drop_rule_item` 独立判定一次。
- `probability = null` 时按 `1` 处理。
- `probability <= 0` 不掉。
- `probability >= 1` 必掉。
- `0 < probability < 1` 时使用统一随机源判定。
- 命中后数量在 `quantity_min ~ quantity_max` 间随机。
- `weight` 不参与 `INDEPENDENT`。
- `target_type = ITEM / CURRENCY` 都进入 `DropRollResult`，但本阶段不发放。

### WEIGHTED

用于 MAP_NODE 掉落。

阶段 3.4 最小规则：

- `roll_count_min/roll_count_max` 决定抽取次数。
- 如果 `roll_count_min` 或 `roll_count_max` 缺失，默认都为 `1`。
- 如果 `roll_count_max < roll_count_min`，按 `roll_count_min` 处理。
- 每次从 `weight > 0` 的 enabled 条目中加权抽取 1 个。
- 当前允许重复抽取，因为 `drop_rule_item` 尚无“不放回”字段。
- `probability` 不参与 `WEIGHTED`。
- 命中后数量在 `quantity_min ~ quantity_max` 间随机。
- 所有 `weight` 无效时，该规则返回空，不做兜底。

抽取次数：

```text
rollCount = randomIntInclusive(roll_count_min, roll_count_max)
```

权重抽取：

```text
totalWeight = sum(weight > 0)
ticket = randomIntInclusive(1, totalWeight)
按条目顺序累加 weight，累加值 >= ticket 的条目命中
```

排序：

- 条目读取按 `priority ASC, id ASC`。
- `WEIGHTED` 抽取也使用该顺序，保证固定 seed 下可预测。

## 四、随机性设计

不要在业务代码散落 `new Random()`。

新增集中随机源接口：

```java
public interface DropRandomSource {
    double nextDouble();
    int nextIntInclusive(int min, int max);
}
```

生产实现：

```java
@Component
public class DefaultDropRandomSource implements DropRandomSource {
    private final SecureRandom random = new SecureRandom();

    public double nextDouble() {
        return random.nextDouble();
    }

    public int nextIntInclusive(int min, int max) {
        if (max <= min) {
            return min;
        }
        return min + random.nextInt(max - min + 1);
    }
}
```

测试实现：

- 使用固定序列随机源，避免概率测试不稳定。
- 不依赖“固定 seed 下不同 JDK 随机序列是否一致”。

建议测试 helper：

```java
final class FixedDropRandomSource implements DropRandomSource {
    private final Queue<Double> doubles = new ArrayDeque<>();
    private final Queue<Integer> ints = new ArrayDeque<>();

    FixedDropRandomSource doubles(double... values) { ... }
    FixedDropRandomSource ints(int... values) { ... }
}
```

`DropRollContext` 允许覆盖随机源：

```java
public record DropRollContext(
        Long playerId,
        String playerRealm,
        DropRandomSource randomSource
) {
    public static DropRollContext empty() {
        return new DropRollContext(null, null, null);
    }
}
```

`DropService` 逻辑：

```text
context.randomSource != null
-> 使用 context 随机源

否则
-> 使用构造器注入的 DefaultDropRandomSource
```

## 五、返回模型设计

### DropRollResult

```java
public record DropRollResult(
        String ownerType,
        Long ownerId,
        String ownerCode,
        Long dropRuleId,
        String dropMode,
        List<DropRollItemResult> rewards
) {
    public boolean empty() {
        return rewards == null || rewards.isEmpty();
    }

    public static DropRollResult empty(String ownerType, Long ownerId) {
        return new DropRollResult(ownerType, ownerId, null, null, null, List.of());
    }
}
```

说明：

- 字段名使用 `rewards`，不使用 `items`，因为 `target_type` 可能是 `CURRENCY`。
- 阶段 3.4 若一个 owner 有多条 enabled `drop_rule`，建议把所有规则的命中结果合并到同一个 `DropRollResult.rewards`。
- `dropRuleId/dropMode/ownerCode` 使用首个参与计算的 enabled 规则填充，后续如需要多规则详情可扩展为 `ruleResults`。

### DropRollItemResult

```java
public record DropRollItemResult(
        String targetType,
        Long targetId,
        String targetCode,
        Integer quantity,
        String bindType,
        Long sourceRuleId,
        Long sourceRuleItemId
) {}
```

说明：

- 不直接操作 `player_item`。
- 不直接表示“物品”，统一用 target 模型。
- 后续 `RewardService` 可根据 `targetType` 路由到物品、货币、资源发放逻辑。

### DropRulePreviewVO

阶段 3.4 如果实现 preview，建议只做 service 返回对象，不开放 HTTP：

```java
public record DropRulePreviewVO(
        String ownerType,
        Long ownerId,
        List<DropRulePreviewRuleVO> rules
) {}

public record DropRulePreviewRuleVO(
        Long ruleId,
        String ownerCode,
        String name,
        String dropMode,
        Integer rollCountMin,
        Integer rollCountMax,
        Integer enabled,
        List<DropRulePreviewItemVO> items
) {}

public record DropRulePreviewItemVO(
        Long ruleItemId,
        String targetType,
        Long targetId,
        String targetCode,
        BigDecimal probability,
        Integer weight,
        Integer quantityMin,
        Integer quantityMax,
        String bindType,
        Integer enabled
) {}
```

## 六、后端新增/修改文件清单

### 新增文件

```text
backend/src/main/java/com/xiuxian/game/drop/model/DropRollContext.java
backend/src/main/java/com/xiuxian/game/drop/model/DropRollResult.java
backend/src/main/java/com/xiuxian/game/drop/model/DropRollItemResult.java
backend/src/main/java/com/xiuxian/game/drop/model/DropRuleMode.java
backend/src/main/java/com/xiuxian/game/drop/model/DropRulePreviewVO.java
backend/src/main/java/com/xiuxian/game/drop/model/DropRulePreviewRuleVO.java
backend/src/main/java/com/xiuxian/game/drop/model/DropRulePreviewItemVO.java
backend/src/main/java/com/xiuxian/game/drop/random/DropRandomSource.java
backend/src/main/java/com/xiuxian/game/drop/random/DefaultDropRandomSource.java
backend/src/main/java/com/xiuxian/game/drop/service/DropService.java
backend/src/test/java/com/xiuxian/game/drop/service/DropServiceTest.java
```

### 修改文件

```text
backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleMapper.java
```

建议新增查询：

```java
@Select("""
        SELECT *
        FROM drop_rule
        WHERE owner_type = #{ownerType}
          AND owner_id = #{ownerId}
          AND enabled = 1
        ORDER BY priority, id
        """)
List<DropRule> selectEnabledRulesByOwner(@Param("ownerType") String ownerType, @Param("ownerId") Long ownerId);
```

```text
backend/src/main/java/com/xiuxian/game/drop/mapper/DropRuleItemMapper.java
```

建议新增查询：

```java
@Select("""
        SELECT *
        FROM drop_rule_item
        WHERE drop_rule_id = #{dropRuleId}
          AND enabled = 1
        ORDER BY priority, id
        """)
List<DropRuleItem> selectEnabledItemsByRuleId(@Param("dropRuleId") Long dropRuleId);
```

### 不新增文件

- 不新增 Controller。
- 不新增 HTTP 接口。
- 不新增 Flyway。
- 不新增前端文件。
- 不新增 `reward_rule/condition_rule/cost_rule/effect_rule`。

## 七、不修改范围

阶段 3.4 严格不修改：

- `BattleEngine`
- `RewardService`
- 战斗实际掉落执行
- 地图/探索实际掉落执行
- 玩家背包写入逻辑
- `reward_record` 写入逻辑
- `npc_template.drop_table_json` 删除逻辑
- `map_node_item_drop` 删除逻辑
- `LegacyNpcDropSourceAdapter`
- `MapNodeDropRelationProvider`
- `/api/items/catalog`
- `ItemCatalogResponse`
- 前端页面
- Flyway 迁移脚本

阶段 3.4 也不做：

- 不接入 NPC 战斗掉落。
- 不接入 MAP_NODE 采集/探索掉落。
- 不做 condition/cost/effect 规则。
- 不做 GM 后台。
- 不做 HTTP preview 接口。

## 八、测试设计

新增 `DropServiceTest`，使用手写 fake mapper 或轻量 stub，不依赖真实数据库。

### 测试 1：INDEPENDENT probability = 1 必掉

准备：

- enabled `drop_rule.dropMode = INDEPENDENT`
- enabled `drop_rule_item.probability = 1`
- `target_type = ITEM`
- `quantity_min = quantity_max = 1`

断言：

- `DropRollResult.empty() == false`
- `rewards.size() == 1`
- `targetCode` 等于配置值
- `quantity = 1`

### 测试 2：INDEPENDENT probability = 0 不掉

准备：

- `probability = 0`

断言：

- `rewards` 为空。

### 测试 3：INDEPENDENT 固定随机源概率可预测

准备：

- 两个条目：
  - A: probability = 0.25
  - B: probability = 0.25
- 固定 `nextDouble` 序列：
  - `0.10` 命中 A
  - `0.30` 未命中 B

断言：

- 只返回 A。

### 测试 4：INDEPENDENT quantity_min/max 生效

准备：

- `probability = 1`
- `quantity_min = 2`
- `quantity_max = 5`
- 固定 `nextIntInclusive(2, 5)` 返回 `4`

断言：

- `quantity = 4`

### 测试 5：WEIGHTED 只从 weight > 0 中抽取

准备：

- `dropMode = WEIGHTED`
- `roll_count_min = roll_count_max = 1`
- 条目：
  - A weight = 0
  - B weight = -1
  - C weight = 10

断言：

- 只可能返回 C。

### 测试 6：WEIGHTED 固定随机源抽取结果可预测

准备：

- 条目按 priority/id 排序：
  - A weight = 2
  - B weight = 3
  - C weight = 5
- totalWeight = 10
- 固定 ticket = 4

断言：

- 命中 B。

### 测试 7：disabled drop_rule 不参与

准备：

- mapper 对 owner 返回空 enabled rules，或 fake 数据中 disabled 不被 mapper 返回。

断言：

- `DropRollResult.empty() == true`

### 测试 8：disabled drop_rule_item 不参与

准备：

- mapper 对 rule 只返回 enabled item，或 fake 数据中 disabled 不被 mapper 返回。
- enabled item 为空。

断言：

- `DropRollResult.empty() == true`

### 测试 9：target_type = CURRENCY 能进入结果

准备：

- `target_type = CURRENCY`
- `target_id = null`
- `target_code = SPIRIT_STONE`
- `probability = 1`
- `quantity_min = 5`
- `quantity_max = 5`

断言：

- `targetType = CURRENCY`
- `targetId = null`
- `targetCode = SPIRIT_STONE`
- `quantity = 5`

### 测试 10：没有 drop_rule 时返回空结果

准备：

- `selectEnabledRulesByOwner` 返回空。

断言：

- `ownerType/ownerId` 保留。
- `dropRuleId/dropMode/ownerCode` 为空。
- `rewards` 为空。

### 额外建议测试

- `WEIGHTED` 所有 weight 无效时返回空。
- `roll_count_min = 2, roll_count_max = 2` 时返回两次抽取结果，允许重复。
- `quantity_max < quantity_min` 时数量按 `quantity_min`。

## 九、风险点

### 1. 多规则结果模型可能后续需要扩展

阶段 3.4 的 `DropRollResult` 为了最小闭环保留单个 `dropRuleId/dropMode` 字段，并把多规则奖励合并到 `rewards`。

风险：

- 后续 GM 预览可能需要展示每条规则独立命中情况。

处理：

- 阶段 3.4 不过度设计。
- 后续接入实际执行前如有需要，再扩展 `ruleResults`。

### 2. WEIGHTED 是否允许重复抽取尚未业务确认

阶段 3.4 先允许重复抽取。

风险：

- 地图采集可能期望同一次 roll 不重复。

处理：

- 后续增加 `replacement_mode` 或 `allow_duplicate` 配置。
- 在切换实际地图掉落执行前确认。

### 3. drop_type/channel 未建模

阶段 3.3 已记录 `GATHER/SKILL_MANUAL` 仍未结构化。

风险：

- 如果 3.4 后直接接入地图实际掉落，会丢失采集和功法玉简通道差异。

处理：

- 3.4 不接入地图执行。
- 接入前必须先做 `drop_channel/drop_type` 或规则组/channel 设计。

### 4. 条件规则尚未接入

`condition_rule_group_id` 暂不生效。

风险：

- 后续境界限制、地图条件、活动条件不能在 3.4 中执行。

处理：

- 3.4 明确只处理 enabled、概率、权重、数量。
- `realm_min/realm_max` 本阶段只保留字段，不执行判断。

### 5. 随机源测试稳定性

如果直接使用 `Random(seed)`，测试可能与实现细节耦合。

处理：

- 使用固定序列 `DropRandomSource` 测试 double/int 返回值。

## 十、完成后进入下一阶段的条件

阶段 3.4 完成条件：

- `DropService.roll(ownerType, ownerId, context)` 可对 `INDEPENDENT` 和 `WEIGHTED` 返回稳定结果。
- `DropService.preview(ownerType, ownerId)` 可返回只读规则概览。
- `DropRollResult` 不触发任何数据库写入和奖励发放。
- 没有 legacy fallback 进入 `DropService`。
- 10 项核心测试通过。
- `mvn test` 通过。
- `npm run build` 通过。
- 禁止范围无 diff。
- 阶段结果写入 `docs/phase-3-4-implementation-result.md`。

完成 3.4 后建议下一阶段不要直接切换业务执行，先进入：

```text
3.5：drop_channel/drop_type 建模方案，补齐 MAP_NODE 的 GATHER/SKILL_MANUAL 语义
```

之后再考虑：

```text
3.6：NPC 战斗掉落执行切换到 DropService，只计算不改变发放接口契约
3.7：地图节点掉落执行切换到 DropService
```
