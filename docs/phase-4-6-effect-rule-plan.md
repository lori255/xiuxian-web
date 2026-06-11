# 阶段 4.6 执行计划：effect_rule 替换 item_template.effect_json 第一轮

## 一、阶段 4.6 目标

阶段 4.6 的总目标是将：

```text
item_template.effect_json
```

逐步替换为：

```text
effect_rule
effect_rule_item
```

但本阶段第一轮只做最小稳定闭环：

```text
item_template.effect_json
-> effect_rule / effect_rule_item
-> ItemEffectRuleProvider
-> ItemDetailVO.effectText / CodexItemEntryVO.effectText
```

本阶段只切换“物品详情 / 图鉴效果展示”的权威数据源，不切换真实物品使用执行，不切换装备穿戴/强化/售卖评分执行。

## 二、当前 effect_json 结构和使用链路分析

### 1. item_template.effect_json 当前位置

实体：

```text
backend/src/main/java/com/xiuxian/game/inventory/entity/ItemTemplate.java
```

字段：

```java
private String effectJson;
```

### 2. 可使用物品效果 JSON

解析器：

```text
backend/src/main/java/com/xiuxian/game/inventory/service/ItemEffectParser.java
```

当前格式：

```json
{
  "effects": [
    {
      "type": "HEAL_HP",
      "value": 30
    }
  ]
}
```

当前支持类型：

```text
HEAL_HP
RESTORE_MP
ADD_EXP
CLEAR_PILL_TOXIN
REDUCE_PILL_TOXIN
UNLOCK_SKILL
```

字段语义：

```text
effects[].type：效果类型
effects[].value：效果数值，UNLOCK_SKILL 不需要 value
```

执行链路：

```text
InventoryService.useItem()
-> ItemEffectParser.parse(template.getEffectJson())
-> InventoryService.applyEffects(...)
```

执行行为：

```text
HEAL_HP：按玩家最大气血百分比恢复
RESTORE_MP：按玩家最大灵力百分比恢复
ADD_EXP：增加修为
CLEAR_PILL_TOXIN：清除丹毒
REDUCE_PILL_TOXIN：减少丹毒
UNLOCK_SKILL：通过 playerService.learnSkillFromManual(...) 领悟功法
```

### 3. 装备效果 JSON

解析器：

```text
backend/src/main/java/com/xiuxian/game/player/service/EquipmentEffectParser.java
```

当前格式：

```json
{
  "slot": "WEAPON",
  "hp": 10,
  "mp": 0,
  "attack": 8,
  "defense": 0
}
```

当前支持字段：

```text
slot
hp
mp
attack
defense
effects
```

执行链路：

```text
InventoryService.equipItem()
InventoryService.autoEquip()
InventoryService.equipmentSellPrice()
PlayerService.effectiveStats()
```

注意：

```text
装备 effect_json 既影响展示，也影响战力、穿戴槽位、售卖价格等执行逻辑。
4.6 第一轮不切装备执行，否则会扩大风险面。
```

### 4. 当前展示链路

物品详情：

```text
ItemDetailService
-> LegacyItemEffectAdapter.effectText(item)
-> LegacyItemRelationJsonParser.itemEffectText(item.getEffectJson())
-> ItemDetailVO.effectText
```

图鉴列表：

```text
CodexItemService
-> LegacyItemEffectAdapter.effectText(item)
-> CodexItemEntryVO.effectText
```

用途展示：

```text
LegacyItemEffectAdapter.usagesFor(item)
-> ItemUsageVO(usageType=ITEM_EFFECT, derivedFrom=LEGACY_ITEM_EFFECT)
```

## 三、表结构设计

新增：

```text
effect_rule
effect_rule_item
```

`effect_rule` 建议字段：

```text
id BIGINT PRIMARY KEY
owner_type VARCHAR(32) NOT NULL
owner_id BIGINT NULL
owner_code VARCHAR(128) NOT NULL
name VARCHAR(128) NOT NULL
effect_scope VARCHAR(32) NOT NULL
effect_mode VARCHAR(32) NOT NULL DEFAULT 'APPLY_ALL'
condition_rule_group_id BIGINT NULL
priority INT NOT NULL DEFAULT 0
enabled TINYINT NOT NULL DEFAULT 1
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
```

字段语义：

```text
owner_type：规则归属，4.6 只使用 ITEM
owner_id：item_template.id
owner_code：item_template.code
name：物品名 + '效果'
effect_scope：USABLE_ITEM / EQUIPMENT / SKILL_MANUAL
effect_mode：APPLY_ALL，后续可扩展 RANDOM / CONDITIONAL
condition_rule_group_id：后续条件规则预留
priority：展示和执行排序
enabled：迁移期启停开关
```

索引建议：

```text
UNIQUE KEY uk_effect_rule_owner_scope (owner_type, owner_code, effect_scope)
KEY idx_effect_rule_owner_enabled (owner_type, owner_code, enabled, priority)
KEY idx_effect_rule_scope_enabled (effect_scope, enabled, priority)
```

`effect_rule_item` 建议字段：

```text
id BIGINT PRIMARY KEY
effect_rule_id BIGINT NOT NULL
effect_type VARCHAR(64) NOT NULL
stat_key VARCHAR(64) NULL
value_type VARCHAR(32) NULL
value_amount INT NULL
percent_value INT NULL
duration_rounds INT NULL
target_type VARCHAR(32) NULL
target_code VARCHAR(128) NULL
condition_rule_group_id BIGINT NULL
priority INT NOT NULL DEFAULT 0
enabled TINYINT NOT NULL DEFAULT 1
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
```

字段语义：

```text
effect_type：HEAL_HP / RESTORE_MP / ADD_EXP / CLEAR_PILL_TOXIN / REDUCE_PILL_TOXIN / UNLOCK_SKILL / STAT_BONUS / EQUIPMENT_SLOT
stat_key：HP / MP / ATTACK / DEFENSE 等
value_type：PERCENT / FLAT / CODE / NONE
value_amount：固定数值
percent_value：百分比数值
duration_rounds：后续持续效果预留
target_type / target_code：后续技能、状态、资源等目标预留
```

索引建议：

```text
KEY idx_effect_rule_item_rule (effect_rule_id, enabled, priority)
KEY idx_effect_rule_item_type (effect_type, enabled)
```

外键策略：

```text
effect_rule_item.effect_rule_id 可以外键引用 effect_rule(id)。
owner_id 不强制外键，后续 owner_type 可能扩展。
target_code 不强制外键，后续 target_type 可能是 SKILL / STATUS / RESOURCE。
```

## 四、旧 JSON 到新表迁移策略

新增 Flyway，版本号使用当前最大版本之后：

```text
V72__item_effect_rule.sql
```

迁移范围：

```text
只迁移 item_template.effect_json。
只为 enabled=1 且 effect_json 非空的 item_template 创建 effect_rule。
只插入缺失的默认 effect_rule_item。
不覆盖人工调整过的新规则。
不使用 ON DUPLICATE KEY UPDATE。
不删除 item_template.effect_json。
```

scope 映射：

```text
item_type = EQUIPMENT -> effect_scope = EQUIPMENT
item_type = SKILL_MANUAL -> effect_scope = SKILL_MANUAL
其他可使用物品 -> effect_scope = USABLE_ITEM
```

可使用物品字段映射：

```text
effects[].type = HEAL_HP -> effect_type=HEAL_HP,value_type=PERCENT,percent_value=value
effects[].type = RESTORE_MP -> effect_type=RESTORE_MP,value_type=PERCENT,percent_value=value
effects[].type = ADD_EXP -> effect_type=ADD_EXP,value_type=FLAT,value_amount=value
effects[].type = CLEAR_PILL_TOXIN -> effect_type=CLEAR_PILL_TOXIN,value_type=NONE
effects[].type = REDUCE_PILL_TOXIN -> effect_type=REDUCE_PILL_TOXIN,value_type=FLAT,value_amount=value
effects[].type = UNLOCK_SKILL -> effect_type=UNLOCK_SKILL,value_type=NONE
```

装备字段映射：

```text
slot -> effect_type=EQUIPMENT_SLOT,value_type=CODE,target_code=slot
hp -> effect_type=STAT_BONUS,stat_key=HP,value_type=FLAT,value_amount=hp
mp -> effect_type=STAT_BONUS,stat_key=MP,value_type=FLAT,value_amount=mp
attack -> effect_type=STAT_BONUS,stat_key=ATTACK,value_type=FLAT,value_amount=attack
defense -> effect_type=STAT_BONUS,stat_key=DEFENSE,value_type=FLAT,value_amount=defense
```

无法完整迁移项：

```text
如果 effect_json 中出现未观察到的字段或嵌套效果，本阶段不强行推断。
未知 effects[].type 记录为数据清理项，展示 fallback 仍可读取旧 effect_json。
EquipmentEffectParser 当前允许字段 effects，但执行逻辑未消费该字段，本阶段不为其强行建模。
```

是否需要审计日志：

```text
4.6 第一轮不新增审计表。
通过校验 SQL 输出未知 effect type、未生成 effect_rule 的 item、未生成 effect_rule_item 的 item。
```

## 五、后端新增/修改文件清单

新增：

```text
backend/src/main/java/com/xiuxian/game/effect/entity/EffectRule.java
backend/src/main/java/com/xiuxian/game/effect/entity/EffectRuleItem.java
backend/src/main/java/com/xiuxian/game/effect/mapper/EffectRuleMapper.java
backend/src/main/java/com/xiuxian/game/effect/mapper/EffectRuleItemMapper.java
backend/src/main/java/com/xiuxian/game/effect/service/ItemEffectRuleProvider.java
backend/src/main/java/com/xiuxian/game/effect/service/ItemEffectTextAssembler.java
backend/src/main/resources/db/migration/V72__item_effect_rule.sql
backend/src/test/java/com/xiuxian/game/effect/service/ItemEffectRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/inventory/service/ItemDetailServiceEffectRuleTest.java
backend/src/test/java/com/xiuxian/game/codex/service/CodexItemServiceEffectRuleTest.java
```

修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/service/ItemDetailService.java
backend/src/main/java/com/xiuxian/game/codex/service/CodexItemService.java
backend/src/main/java/com/xiuxian/game/inventory/source/LegacyItemEffectAdapter.java
```

可选修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/source/ItemUsageAggregationService.java
```

仅当当前用途展示由 `LegacyItemEffectAdapter.usagesFor(item)` 直接提供时，改为：

```text
EffectRule usage provider 优先
-> 新表无 enabled effect_rule 时 fallback LegacyItemEffectAdapter
```

## 六、展示读取切换策略

物品详情 / 图鉴 effectText 读取顺序：

```text
ItemEffectRuleProvider.effectText(item)
-> 如果存在 enabled effect_rule/effect_rule_item，使用新表组装 effectText
-> 如果不存在，fallback LegacyItemEffectAdapter.effectText(item)
```

用途展示读取顺序：

```text
ItemEffectRuleProvider.usagesFor(item)
-> 如果存在 enabled effect_rule/effect_rule_item，返回 ItemUsageVO derivedFrom=EFFECT_RULE
-> 如果不存在，fallback LegacyItemEffectAdapter.usagesFor(item) derivedFrom=LEGACY_ITEM_EFFECT
```

对外契约：

```text
ItemDetailVO 不变。
CodexItemEntryVO 不变。
ItemUsageVO 不变。
前端无需修改。
```

`derivedFrom`：

```text
新表来源：EFFECT_RULE
legacy fallback：LEGACY_ITEM_EFFECT
```

## 七、不修改范围

本阶段禁止：

```text
不修改 InventoryService.useItem() 的真实执行链路
不修改 ItemEffectParser 的执行语义
不修改 EquipmentEffectParser 的执行语义
不修改 PlayerService.effectiveStats() 的装备效果读取
不修改装备穿戴、卸下、强化、修理、售卖价格执行
不删除 item_template.effect_json
不删除 LegacyItemEffectAdapter
不删除 LegacyItemRelationJsonParser
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 WorldMapService
不修改 RewardService
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
不新增 HTTP 接口
不迁移 facility_template.effect_json
不迁移 skill_effect 或 skill 被动效果
```

## 八、验证方式

Flyway：

```text
真实 MySQL 8.4 执行 V72 成功。
SHOW TABLES LIKE 'effect_rule' 返回 effect_rule。
SHOW TABLES LIKE 'effect_rule_item' 返回 effect_rule_item。
effect_rule WHERE owner_type='ITEM' 有数据。
effect_rule_item 按 effect_type 分布符合 item_template.effect_json。
未知 effect_type 查询为空或输出数据清理项。
```

建议校验 SQL：

```sql
SELECT COUNT(*) FROM effect_rule WHERE owner_type = 'ITEM';
SELECT effect_scope, COUNT(*) FROM effect_rule GROUP BY effect_scope;
SELECT effect_type, COUNT(*) FROM effect_rule_item GROUP BY effect_type;

SELECT item.code, item.effect_json
FROM item_template item
WHERE item.enabled = 1
  AND item.effect_json IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM effect_rule rule
      WHERE rule.owner_type = 'ITEM'
        AND rule.owner_code = item.code
  );
```

后端测试：

```bash
cd backend
mvn -q -Dtest=ItemEffectRuleProviderTest test
mvn -q -Dtest=ItemDetailServiceEffectRuleTest test
mvn -q -Dtest=CodexItemServiceEffectRuleTest test
mvn test
```

前端验证：

```bash
cd frontend
npm run build
```

行为验证：

```text
LOW_HEAL_PILL 详情 effectText 优先来自 EFFECT_RULE。
IRONWOOD_SWORD 等装备详情 effectText 优先来自 EFFECT_RULE。
SKILL_MANUAL 详情 effectText 优先来自 EFFECT_RULE。
禁用对应 effect_rule 后，详情 fallback 到 LEGACY_ITEM_EFFECT。
ItemDetailVO / CodexItemEntryVO 字段结构不变。
InventoryService.useItem() 行为不变。
装备穿戴和 effectiveStats 行为不变。
```

禁止范围检查：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

4.6 本身不应新增修改这些文件。

## 九、风险点

```text
item_template.effect_json 同时承载可使用物品效果和装备属性，语义不完全一致。
装备 effect_json 当前影响执行链路，4.6 第一轮不能切执行。
UNLOCK_SKILL 的实际技能归属不在 effect_json 中，由 playerService.learnSkillFromManual(...) 按物品 ID 推导，effect_rule 只能表达“触发领悟功法”。
EquipmentEffectParser 允许 effects 字段但当前执行未消费，迁移时不能凭空设计执行语义。
展示文案必须与 LegacyItemEffectAdapter 当前文案保持足够一致，避免前端展示突变。
```

## 十、完成后进入下一阶段的条件

```text
V72 在真实 MySQL 8.4 执行成功。
effect_rule/effect_rule_item 覆盖当前 item_template.effect_json。
ItemDetailVO.effectText 和 CodexItemEntryVO.effectText 优先来自新表。
禁用或缺失新表规则时 fallback LegacyItemEffectAdapter。
前端无需修改且 npm run build 通过。
mvn test 通过。
禁止范围无新增 diff。
InventoryService.useItem() 和装备执行链路未切换。
```

完成后再评估：

```text
4.6-B：ItemEffectExecutor，将可使用物品执行从 item_template.effect_json 切换到 effect_rule。
4.6-C：EquipmentEffectProvider，将装备属性执行从 item_template.effect_json 切换到 effect_rule。
4.6-D：LegacyItemEffectAdapter 降级与 item_template.effect_json 删除准备。
```
