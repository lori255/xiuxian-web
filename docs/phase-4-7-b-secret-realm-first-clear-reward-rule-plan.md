# 阶段 4.7-B 执行计划：secret_realm_template.first_clear_reward_json 首通奖励规则化

## 一、阶段 4.7-B 目标

阶段 4.7-B 只迁移：

```text
secret_realm_template.first_clear_reward_json
-> reward_rule/reward_rule_item(owner_type = SECRET_REALM_FIRST_CLEAR)
```

本阶段让秘境首通奖励在开关开启且新规则存在时走：

```text
reward_rule/reward_rule_item
-> RewardGrantTargetCommand
-> RewardGrantCommand
-> RewardGrantExecutor.grant()
```

但必须保留旧：

```text
RewardService.grant(first_clear_reward_json)
```

fallback。

## 二、当前首通奖励链路分析

当前执行链路：

```text
SecretRealmService.claim()
-> firstClear 判断
-> RewardService.grant(playerId, template.firstClearRewardJson, "SECRET_REALM_FIRST_CLEAR", template.code)
```

当前 `first_clear_reward_json` 格式与旧 `RewardService` rewardJson 一致：

```json
{
  "exp": 120,
  "spiritStone": 20,
  "items": [
    {
      "code": "CLEAR_TOXIN_PILL",
      "quantity": 1
    }
  ]
}
```

## 三、阶段 4.7-B 范围

允许：

```text
新增 SecretRealmFirstClearRewardRuleProvider
扩展 RewardRuleGrantService.grantSecretRealmFirstClear(...)
新增 V74__secret_realm_first_clear_reward_rule.sql
修改 SecretRealmService.claim() 首通奖励发放路径
新增 SecretRealmFirstClearRewardRuleProviderTest
扩展 SecretRealmServiceRewardRuleTest
新增阶段实现结果文档
更新 docs/xiuxian_next_phases_roadmap.md
```

禁止：

```text
不迁移 secret_realm_template.drop_table_json，4.7-A 已处理
不迁移 secret_realm_template.entry_cost_json
不迁移 world_boss_template.contribution_reward_json
不新增 condition_rule / cost_rule
不新增 HTTP 接口
不修改前端页面
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 WorldMapService
不修改 WorldBossService
不修改 RewardService 旧 rewardJson 行为
不删除 secret_realm_template.first_clear_reward_json
不删除旧 fallback
```

## 四、表和数据映射设计

复用既有表：

```text
reward_rule
reward_rule_item
```

`reward_rule` 映射：

```text
owner_type = SECRET_REALM_FIRST_CLEAR
owner_id = secret_realm_template.id
owner_code = secret_realm_template.code
name = secret_realm_template.name + '首通奖励'
reward_mode = GRANT_ALL
priority = secret_realm_template.id
enabled = 1
```

`reward_rule_item` 映射：

```text
first_clear_reward_json.exp -> target_type=STAT,target_code=EXP
first_clear_reward_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE
first_clear_reward_json.items[*].code -> target_type=ITEM,target_id=item_template.id,target_code=item_template.code
first_clear_reward_json.items[*].quantity -> quantity_min / quantity_max
bind_type = BOUND for ITEM
```

## 五、Flyway 回填策略

新增：

```text
V74__secret_realm_first_clear_reward_rule.sql
```

回填规则：

```text
只处理 enabled=1 的 secret_realm_template。
只处理 first_clear_reward_json 为 object 的模板。
只为还没有 SECRET_REALM_FIRST_CLEAR reward_rule 的 realmCode 创建规则。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新规则。
不删除 secret_realm_template.first_clear_reward_json。
```

新增配置开关：

```text
reward.secret-realm-first-clear.enabled=false
```

ID 段建议：

```text
reward_rule.id：7520000000000000000 + ROW_NUMBER()
reward_rule_item.id：7530000000000000000 + ROW_NUMBER()
```

## 六、切换策略

首通奖励发放顺序：

```text
if reward.secret-realm-first-clear.enabled=true
   and enabled reward_rule(owner_type=SECRET_REALM_FIRST_CLEAR, owner_code=realmCode) exists
   and provider can build non-empty targets:
       RewardGrantExecutor.grant(new RewardGrantCommand(...))
else:
       RewardService.grant(playerId, first_clear_reward_json, "SECRET_REALM_FIRST_CLEAR", realmCode)
```

`RewardGrantCommand`：

```text
playerId = 当前玩家
sourceType = SECRET_REALM_FIRST_CLEAR
sourceId = realmCode
reason = 秘境首通奖励
targets = reward_rule_item 转换结果
```

追踪字段：

```text
RewardGrantTargetCommand.dropOwnerType = SECRET_REALM_FIRST_CLEAR
dropOwnerId = secret_realm_template.id
dropOwnerCode = realmCode
sourceRuleId = reward_rule.id
sourceRuleItemId = reward_rule_item.id
sourceDropMode = reward_rule.reward_mode
```

## 七、验证方式

后端测试：

```bash
cd backend
mvn -q -Dtest=SecretRealmFirstClearRewardRuleProviderTest test
mvn -q -Dtest=SecretRealmServiceRewardRuleTest test
mvn test
```

前端验证：

```bash
cd frontend
npm run build
```

真实 MySQL 8.4 Flyway：

```text
V74 在独立验证库执行成功。
reward_rule WHERE owner_type='SECRET_REALM_FIRST_CLEAR' 有数据。
reward_rule_item 覆盖 STAT/EXP、CURRENCY/SPIRIT_STONE、ITEM。
未知 ITEM code 查询为空或输出数据清理项。
reward.secret-realm-first-clear.enabled=false 默认写入 game_config。
```

行为验证：

```text
开关 false：首通奖励继续走旧 RewardService.grant(first_clear_reward_json)。
开关 true + reward_rule 存在：首通奖励走 RewardGrantExecutor。
开关 true + reward_rule 不存在：fallback 旧 first_clear_reward_json。
非首通 claim 不发放首通奖励。
4.7-A 秘境步骤奖励路径不受影响。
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

除前序历史 diff 外，4.7-B 不应新增修改这些文件。

## 八、风险点

```text
SecretRealmService.claim() 会先判断 firstClear，4.7-B 只能替换首通奖励发放，不改变首通判定。
first_clear_reward_json 与 drop_table_json 语义不同，owner_type 必须使用 SECRET_REALM_FIRST_CLEAR，不要复用 SECRET_REALM_STEP。
RewardGrantTargetCommand 的 dropOwner/sourceDropMode 命名仍沿用既有契约，在 reward_rule 场景语义略有偏差。
entry_cost_json 是成本，不应在本阶段塞进 reward_rule。
```

## 九、完成后进入下一阶段的条件

```text
V74 在真实 MySQL 8.4 通过。
SECRET_REALM_FIRST_CLEAR reward_rule 覆盖 first_clear_reward_json。
reward.secret-realm-first-clear.enabled=false 时旧链路行为不变。
开关 true 且规则存在时新链路发放结果与旧 first_clear_reward_json 等价。
fallback 可用。
entry_cost_json 未切换。
WorldBossService 未修改。
mvn test 通过。
npm run build 通过。
禁止范围无 4.7-B 新增 diff。
```

完成 4.7-B 后再进入：

```text
4.7-C：world_boss_template.contribution_reward_json -> reward_rule + 贡献档位条件建模
```
