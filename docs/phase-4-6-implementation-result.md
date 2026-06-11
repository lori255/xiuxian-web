# 阶段 4.6 实现结果：effect_rule 替换 item_template.effect_json 第一轮

## 本次修改文件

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
docs/phase-4-6-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/service/ItemDetailService.java
backend/src/main/java/com/xiuxian/game/codex/service/CodexItemService.java
backend/src/main/java/com/xiuxian/game/inventory/source/ItemUsageAggregationService.java
backend/src/test/java/com/xiuxian/game/inventory/service/ItemDetailServiceTest.java
backend/src/test/java/com/xiuxian/game/codex/service/CodexItemServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V72__item_effect_rule.sql
```

## DDL 说明

新增：

```text
effect_rule
effect_rule_item
```

`effect_rule` 字段：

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

索引和约束：

```text
UNIQUE KEY uk_effect_rule_owner_scope (owner_type, owner_code, effect_scope)
KEY idx_effect_rule_owner_enabled (owner_type, owner_code, enabled, priority)
KEY idx_effect_rule_scope_enabled (effect_scope, enabled, priority)
```

`effect_rule_item` 字段：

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

索引和约束：

```text
KEY idx_effect_rule_item_rule (effect_rule_id, enabled, priority)
KEY idx_effect_rule_item_type (effect_type, enabled)
CONSTRAINT fk_effect_rule_item_rule FOREIGN KEY (effect_rule_id) REFERENCES effect_rule(id)
```

## 迁移策略

本阶段只迁移：

```text
item_template.effect_json
-> effect_rule / effect_rule_item(owner_type = ITEM)
```

回填规则：

```text
只为 enabled=1 且 effect_json 有可识别效果的 item_template 创建 effect_rule。
只插入缺失的默认 effect_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新规则。
不删除 item_template.effect_json。
```

scope 映射：

```text
item_type = EQUIPMENT -> effect_scope = EQUIPMENT
item_type = SKILL_MANUAL -> effect_scope = SKILL_MANUAL
其他可使用物品 -> effect_scope = USABLE_ITEM
```

效果映射：

```text
HEAL_HP -> effect_type=HEAL_HP,value_type=PERCENT,percent_value=value
RESTORE_MP -> effect_type=RESTORE_MP,value_type=PERCENT,percent_value=value
ADD_EXP -> effect_type=ADD_EXP,value_type=FLAT,value_amount=value
CLEAR_PILL_TOXIN -> effect_type=CLEAR_PILL_TOXIN,value_type=NONE
REDUCE_PILL_TOXIN -> effect_type=REDUCE_PILL_TOXIN,value_type=FLAT,value_amount=value
UNLOCK_SKILL -> effect_type=UNLOCK_SKILL,value_type=NONE
装备 slot -> effect_type=EQUIPMENT_SLOT,value_type=CODE,target_code=slot
装备 hp/mp/attack/defense -> effect_type=STAT_BONUS,stat_key=HP/MP/ATTACK/DEFENSE,value_type=FLAT,value_amount=数值
```

ID 段：

```text
effect_rule.id：7400000000000000000 + ROW_NUMBER()
effect_rule_item.id：7410000000000000000 + ROW_NUMBER()
```

## 核心逻辑说明

新增 `ItemEffectRuleProvider`：

```text
按 owner_type=ITEM、owner_code=item.code 查询 enabled effect_rule。
按 effect_rule_id 查询 enabled effect_rule_item。
按 priority/id 排序。
组装 effectText。
生成 ItemUsageVO，derivedFrom = EFFECT_RULE。
```

新增 `ItemEffectTextAssembler`：

```text
HEAL_HP -> 恢复气血 N%
RESTORE_MP -> 恢复灵力 N%
ADD_EXP -> 修为 +N
CLEAR_PILL_TOXIN -> 清除丹毒
REDUCE_PILL_TOXIN -> 化解丹毒 N 层
UNLOCK_SKILL -> 领悟功法
EQUIPMENT_SLOT -> 槽位：武器/防具/法器/靴履
STAT_BONUS -> 气血/灵力/攻击/防御 +N
```

展示读取顺序：

```text
ItemEffectRuleProvider.effectText(item)
-> 有文本时作为 ItemDetailVO.effectText / CodexItemEntryVO.effectText
-> 无文本时 fallback LegacyItemEffectAdapter.effectText(item)
```

用途读取顺序：

```text
ItemEffectRuleProvider.usagesFor(item)
-> 非空时返回 derivedFrom=EFFECT_RULE
-> 空时 fallback LegacyItemEffectAdapter.usagesFor(item)
```

## 兼容策略

继续保留：

```text
item_template.effect_json
LegacyItemEffectAdapter
LegacyItemRelationJsonParser.itemEffectText(...)
ItemEffectParser
EquipmentEffectParser
InventoryService.useItem()
装备穿戴 / 自动穿戴 / 装备评分 / PlayerService.effectiveStats()
```

临时兼容原因：

```text
4.6 第一轮只切展示权威数据源。
item_template.effect_json 仍是物品使用执行和装备属性执行的数据源。
装备效果 JSON 同时影响槽位、属性、战力和售价，不能在展示迁移阶段一并切执行。
```

删除条件：

```text
ItemEffectExecutor 已将可使用物品执行切到 effect_rule。
EquipmentEffectProvider 已将装备属性执行切到 effect_rule。
物品详情、图鉴、用途展示均不再 fallback LegacyItemEffectAdapter。
线上验证所有物品使用和装备穿戴行为无异常。
GM/配置侧不再写 item_template.effect_json。
mvn test 和 npm run build 通过。
真实 MySQL Flyway 验证通过。
```

## fallback 策略

```text
新表存在 enabled effect_rule/effect_rule_item：展示读取新表。
新表缺失、禁用或无法生成文本：回退 LegacyItemEffectAdapter。
legacy fallback 只属于迁移期脚手架，不作为最终模型。
```

## TDD 过程

RED：

```bash
cd backend
mvn -q -Dtest=ItemEffectRuleProviderTest,ItemDetailServiceEffectRuleTest,CodexItemServiceEffectRuleTest test
```

预期失败：

```text
cannot find symbol: ItemEffectRuleProvider
package com.xiuxian.game.effect.entity does not exist
```

GREEN：

```bash
cd backend
mvn -q -Dtest=ItemEffectRuleProviderTest,ItemDetailServiceEffectRuleTest,CodexItemServiceEffectRuleTest,ItemDetailServiceTest,CodexItemServiceTest test
```

结果：

```text
通过。
```

## 测试覆盖

新增 `ItemEffectRuleProviderTest`：

```text
enabled effect_rule_item 按 priority 组装 effectText。
无 enabled effect_rule 时返回空文本。
usagesFor 返回 derivedFrom=EFFECT_RULE 的 ItemUsageVO。
```

新增 `ItemDetailServiceEffectRuleTest`：

```text
ItemDetailVO.effectText 优先使用 EFFECT_RULE。
EFFECT_RULE 无文本时 fallback legacy effect_json。
```

新增 `CodexItemServiceEffectRuleTest`：

```text
CodexItemEntryVO.effectText 优先使用 EFFECT_RULE。
EFFECT_RULE 无文本时 fallback legacy effect_json。
```

补充既有测试：

```text
ItemDetailServiceTest 显式验证 legacy fallback 不被破坏。
CodexItemServiceTest 显式验证 legacy fallback 不被破坏。
```

## 真实 MySQL 8.4 Flyway 验证

验证库：

```text
xiuxian_game_phase46_v72
```

验证命令：

```bash
cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase46_v72 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_PASSWORD= \
REDIS_DATABASE=0 \
SERVER_PORT=0 \
timeout 70s mvn spring-boot:run
```

结果：

```text
Successfully applied 72 migrations to schema `xiuxian_game_phase46_v72`, now at version v72
```

校验 SQL 结果：

```text
flyway 71 success=1
flyway 72 success=1
SHOW TABLES LIKE 'effect_rule'：effect_rule
SHOW TABLES LIKE 'effect_rule_item'：effect_rule_item
effect_rule_count = 177
```

effect_scope 分布：

```text
EQUIPMENT = 30
SKILL_MANUAL = 126
USABLE_ITEM = 21
```

effect_type 分布：

```text
ADD_EXP = 12
CLEAR_PILL_TOXIN = 1
EQUIPMENT_SLOT = 30
HEAL_HP = 7
REDUCE_PILL_TOXIN = 1
RESTORE_MP = 16
STAT_BONUS = 77
UNLOCK_SKILL = 126
```

未知旧 effects[].type：

```text
无输出。
```

环境说明：

```text
首次启动时未覆盖 .env，误连到 .env 指向的 xiuxian_web_test，并将 V64-V72 应用到该库。
随后使用显式环境变量在本地 MySQL 8.4 容器独立库 xiuxian_game_phase46_v72 重新完成 V72 验证。
```

## 验证命令和结果

后端全量测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 635, Failures: 0, Errors: 0, Skipped: 9
BUILD SUCCESS
```

前端构建：

```bash
cd frontend
npm run build
```

结果：

```text
成功。
```

禁止范围 diff 检查：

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

输出：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
frontend/src/views/ItemCodexView.vue
```

说明：

```text
这些是前序阶段历史 diff。
4.6 未新增修改 BattleEngine / RewardService / WorldMapService / ItemCatalogResponse / InventoryController / 前端页面。
4.6 修改的展示接入文件为 ItemDetailService、CodexItemService、ItemUsageAggregationService。
```

## 未完成事项

```text
item_template.effect_json 未删除。
InventoryService.useItem() 仍从 item_template.effect_json 读取执行效果。
EquipmentEffectParser / PlayerService.effectiveStats() 仍从 item_template.effect_json 读取装备效果。
LegacyItemEffectAdapter 仍作为展示 fallback。
EffectRuleProvider 当前按单物品查询，后续如图鉴规模扩大可增加批量查询。
```

## 下一阶段建议

下一阶段按路线进入：

```text
4.7：秘境 / 世界 Boss 掉落和奖励规则化
```

建议继续拆小：

```text
4.7-A：只迁移 secret_realm_template.drop_table_json 的秘境步骤奖励到 reward_rule/drop_rule 展示或只读规则。
4.7-B：迁移 secret_realm_template.first_clear_reward_json 到 reward_rule。
4.7-C：迁移 world_boss_template.contribution_reward_json 到 reward_rule，注意它是贡献档位奖励，不应强塞 drop_rule。
```
