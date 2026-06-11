# 阶段 4.7 执行计划：秘境 / 世界 Boss 掉落和奖励规则化

## 一、阶段 4.7 目标

阶段 4.7 的总目标是迁移：

```text
secret_realm_template.drop_table_json
secret_realm_template.first_clear_reward_json
world_boss_template.contribution_reward_json
```

根据真实语义拆到：

```text
drop_rule/drop_rule_item
reward_rule/reward_rule_item
```

但 4.7 第一轮不做“大而全”迁移。本阶段建议拆成：

```text
4.7-A：secret_realm_template.drop_table_json 秘境步骤奖励规则化
4.7-B：secret_realm_template.first_clear_reward_json 首通奖励规则化
4.7-C：world_boss_template.contribution_reward_json 世界 Boss 贡献档位奖励规则化
```

本计划只作为阶段 4.7 的总计划和 4.7-A 的执行边界。确认后先实施 4.7-A。

## 二、当前秘境 / 世界 Boss JSON 结构分析

### 1. secret_realm_template

表结构：

```text
id
code
name
min_realm
entrance_tile_rule_json / entrance_rule_json
entry_cost_json
step_count
drop_table_json
first_clear_reward_json
enabled
created_at
updated_at
```

`drop_table_json` 样例：

```json
[
  {
    "step": 1,
    "type": "GATHER",
    "title": "辨草入径",
    "reward": {
      "exp": 35,
      "items": [
        {
          "code": "SPIRIT_HERB",
          "quantity": 1
        }
      ]
    }
  },
  {
    "step": 2,
    "type": "EVENT",
    "title": "灵露分流",
    "reward": {
      "exp": 45,
      "spiritStone": 8
    }
  }
]
```

字段语义：

```text
step：秘境层数
type：GATHER / EVENT / BATTLE / BOSS / TRAP 等步骤类型
title：步骤标题
reward：该步骤完成奖励，格式类似旧 RewardService rewardJson
reward.exp：修为
reward.spiritStone：灵石
reward.items[].code：物品 code
reward.items[].quantity：物品数量
```

当前执行链路：

```text
SecretRealmService.advance()
-> stepSpec(template, nextStep)
-> rewardNode = step.path("reward")
-> RewardService.grant(playerId, rewardNode.toString(), "SECRET_REALM_STEP", template.code + ":" + step)
```

战斗步骤执行链路：

```text
SecretRealmService.advance()
-> battleService.startNpcBattle(...)
-> onSecretRealmBattleFinished(...)
-> completeStep(...)
-> RewardService.grant(..., "SECRET_REALM_STEP", ...)
```

`first_clear_reward_json` 样例：

```json
{
  "exp": 120,
  "items": [
    {
      "code": "CLEAR_TOXIN_PILL",
      "quantity": 1
    }
  ]
}
```

当前首通执行链路：

```text
SecretRealmService.claim()
-> firstClear 判断
-> RewardService.grant(playerId, template.firstClearRewardJson, "SECRET_REALM_FIRST_CLEAR", template.code)
```

`entry_cost_json` 当前只在 4.7 中分析，不迁移：

```text
SecretRealmService.start()
-> entrySpiritStoneCost(template)
-> playerMapper.spendSpiritStone(...)
```

### 2. world_boss_template

表结构：

```text
id
code
name
realm
max_hp
attack
defense
duration_hours
attack_cooldown_seconds
npc_template_id
contribution_reward_json
enabled
created_at
updated_at
```

`contribution_reward_json` 样例：

```json
[
  {
    "code": "PARTICIPATE",
    "label": "参与",
    "minDamage": 1,
    "reward": {
      "exp": 80,
      "spiritStone": 20,
      "items": [
        {
          "code": "SPIRIT_HERB",
          "quantity": 1
        }
      ]
    }
  },
  {
    "code": "MAIN_FORCE",
    "label": "主力",
    "minPercent": 2,
    "reward": {
      "exp": 310,
      "spiritStone": 88
    }
  }
]
```

字段语义：

```text
code：贡献档位 code
label：贡献档位展示名
minDamage：最低伤害
minPercent：最低伤害百分比
reward：该档位奖励
```

当前执行链路：

```text
WorldBossService.claim()
-> bestEligibleTier(...)
-> rewardService.grant(playerId, tier.rewardJson(), "WORLD_BOSS", spawnId + ":" + tier.code())
```

注意：

```text
world_boss_template.contribution_reward_json 是贡献档位奖励，不是普通掉落。
不应强行塞进 drop_rule。
更合适的目标是 reward_rule/reward_rule_item + condition/threshold 字段或独立 tier 表。
```

## 三、阶段 4.7-A 范围

4.7-A 只做：

```text
secret_realm_template.drop_table_json
-> reward_rule/reward_rule_item(owner_type = SECRET_REALM_STEP)
```

4.7-A 可以让秘境步骤奖励在开关开启且新规则存在时走：

```text
reward_rule/reward_rule_item
-> RewardGrantTargetCommand
-> RewardGrantCommand
-> RewardGrantExecutor.grant()
```

但必须保留旧：

```text
RewardService.grant(rewardJson)
```

fallback。

4.7-A 不迁移：

```text
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
world_boss_template.contribution_reward_json
```

## 四、4.7-A 表和数据映射设计

复用既有表：

```text
reward_rule
reward_rule_item
```

`reward_rule` 映射：

```text
owner_type = SECRET_REALM_STEP
owner_id = secret_realm_template.id
owner_code = secret_realm_template.code + ':' + step
name = secret_realm_template.name + '第' + step + '层奖励'
reward_mode = GRANT_ALL
priority = step
enabled = 1
```

`reward_rule_item` 映射：

```text
reward.exp -> target_type=STAT,target_code=EXP
reward.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE
reward.items[*].code -> target_type=ITEM,target_id=item_template.id,target_code=item_template.code
reward.items[*].quantity -> quantity_min / quantity_max
bind_type = BOUND for ITEM
```

需要保留但 4.7-A 暂不结构化的旧语义：

```text
step.type
step.title
```

处理方式：

```text
不塞进 reward_rule_item 的无关字段。
owner_code 使用 realmCode:step 保证规则定位。
后续如需要结构化展示秘境步骤，可新增 secret_realm_step 或 reward_rule_context。
```

## 五、4.7-A 新增/修改文件清单

新增：

```text
backend/src/main/java/com/xiuxian/game/reward/service/SecretRealmStepRewardRuleProvider.java
backend/src/main/java/com/xiuxian/game/reward/service/SecretRealmRewardRuleGrantService.java
backend/src/main/resources/db/migration/V73__secret_realm_step_reward_rule.sql
backend/src/test/java/com/xiuxian/game/reward/service/SecretRealmStepRewardRuleProviderTest.java
backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceRewardRuleTest.java
docs/phase-4-7-secret-realm-world-boss-rule-plan.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java
docs/xiuxian_next_phases_roadmap.md
```

不修改：

```text
WorldBossService.java
world_boss_template.contribution_reward_json
secret_realm_template.first_clear_reward_json
secret_realm_template.entry_cost_json
RewardService.grant(rewardJson) 行为
```

## 六、4.7-A 切换策略

新增开关：

```text
reward.secret-realm-step.enabled=false
```

秘境步骤奖励发放顺序：

```text
if reward.secret-realm-step.enabled=true
   and enabled reward_rule(owner_type=SECRET_REALM_STEP, owner_code=realmCode:step) exists
   and provider can build non-empty targets:
       RewardGrantExecutor.grant(new RewardGrantCommand(...))
else:
       RewardService.grant(playerId, rewardNode.toString(), "SECRET_REALM_STEP", realmCode + ":" + step)
```

`RewardGrantCommand`：

```text
playerId = 当前玩家
sourceType = SECRET_REALM_STEP
sourceId = realmCode + ":" + step
reason = 秘境步骤奖励
targets = reward_rule_item 转换结果
```

追踪字段：

```text
RewardGrantTargetCommand.dropOwnerType = SECRET_REALM_STEP
dropOwnerId = secret_realm_template.id
dropOwnerCode = realmCode + ":" + step
sourceRuleId = reward_rule.id
sourceRuleItemId = reward_rule_item.id
sourceDropMode = reward_rule.reward_mode
```

## 七、不修改范围

4.7-A 禁止：

```text
不迁移 first_clear_reward_json
不迁移 entry_cost_json
不迁移 world_boss_template.contribution_reward_json
不新增 condition_rule / cost_rule
不新增 HTTP 接口
不修改前端页面
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 WorldMapService
不修改 RewardService 旧 rewardJson 行为
不删除 secret_realm_template.drop_table_json
不删除 secret_realm_template.first_clear_reward_json
不删除 world_boss_template.contribution_reward_json
```

## 八、验证方式

Flyway：

```text
真实 MySQL 8.4 执行 V73 成功。
reward_rule WHERE owner_type='SECRET_REALM_STEP' 有数据。
reward_rule_item 覆盖 STAT/EXP、CURRENCY/SPIRIT_STONE、ITEM。
未知 ITEM code 查询为空或输出数据清理项。
reward.secret-realm-step.enabled=false 默认写入 game_config。
```

后端测试：

```bash
cd backend
mvn -q -Dtest=SecretRealmStepRewardRuleProviderTest test
mvn -q -Dtest=SecretRealmServiceRewardRuleTest test
mvn test
```

前端验证：

```bash
cd frontend
npm run build
```

行为验证：

```text
开关 false：秘境步骤奖励继续走旧 RewardService.grant(rewardJson)。
开关 true + reward_rule 存在：秘境步骤奖励走 RewardGrantExecutor。
开关 true + reward_rule 不存在：fallback 旧 rewardJson。
非战斗步骤 advance 和战斗步骤 completeStep 两条路径均覆盖。
first_clear_reward_json 仍走旧 RewardService.grant。
WorldBossService 无 diff。
```

禁止范围检查：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/worldboss/service/WorldBossService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue
```

除前序历史 diff 外，4.7-A 不应新增修改这些文件。

## 九、风险点

```text
SecretRealmService.advance() 和 completeStep() 都会发放步骤奖励，4.7-A 必须同时覆盖两条路径。
drop_table_json 中 step.type/title 不是奖励目标，本阶段不结构化，后续如果做秘境步骤模型需要单独设计。
RewardGrantTargetCommand 的 dropOwner/sourceDropMode 命名仍沿用 3.5 契约，在 reward_rule 场景语义略有偏差。
world_boss_template.contribution_reward_json 带 minDamage/minPercent 条件，不应在 4.7-A 迁移。
```

## 十、完成后进入下一阶段的条件

```text
V73 在真实 MySQL 8.4 通过。
SECRET_REALM_STEP reward_rule 覆盖 secret_realm_template.drop_table_json 中所有步骤 reward。
reward.secret-realm-step.enabled=false 时旧链路行为不变。
开关 true 且规则存在时新链路发放结果与旧 rewardJson 等价。
fallback 可用。
first_clear_reward_json 未切换。
WorldBossService 未修改。
mvn test 通过。
npm run build 通过。
禁止范围无 4.7-A 新增 diff。
```

完成 4.7-A 后再进入：

```text
4.7-B：secret_realm_template.first_clear_reward_json -> reward_rule(owner_type=SECRET_REALM_FIRST_CLEAR)
4.7-C：world_boss_template.contribution_reward_json -> reward_rule + 贡献档位条件建模
```
