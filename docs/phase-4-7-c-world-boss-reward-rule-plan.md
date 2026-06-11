# 阶段 4.7-C 执行计划：world_boss_template.contribution_reward_json 贡献档位奖励规则化

## 一、阶段 4.7-C 目标

阶段 4.7-C 只迁移：

```text
world_boss_template.contribution_reward_json
-> world_boss_reward_tier
-> reward_rule/reward_rule_item(owner_type = WORLD_BOSS_TIER)
```

世界 Boss 贡献奖励不是普通掉落，不能塞进 `drop_rule`。本阶段把贡献档位条件与奖励目标拆开：

```text
world_boss_reward_tier：承载 code / label / minDamage / minPercent
reward_rule / reward_rule_item：承载该档位实际奖励
```

## 二、当前 WorldBossService 链路分析

当前领取链路：

```text
WorldBossService.claim()
-> bestEligibleTier(template, spawn.maxHp, contribution.damage)
-> rewardService.grant(playerId, tier.rewardJson(), "WORLD_BOSS", spawnId + ":" + tier.code())
```

当前展示链路：

```text
WorldBossService.buildCurrent()
-> rewardTiers(template)
-> WorldBossRewardTierResponse(code, label, thresholdDamage, minPercent, rewardJson, eligible)
```

当前 JSON 语义：

```text
code：贡献档位 code，例如 PARTICIPATE / ASSIST / MAIN_FORCE
label：展示名
minDamage：最低伤害
minPercent：最低伤害百分比
reward：旧 RewardService rewardJson
```

## 三、阶段 4.7-C 范围

允许：

```text
新增 world_boss_reward_tier 表
新增 WorldBossRewardTier entity / mapper / model
新增 WorldBossTierRewardRuleProvider
扩展 RewardRuleGrantService.grantWorldBossTier(...)
新增 V75__world_boss_tier_reward_rule.sql
修改 WorldBossService：开关开启且新档位存在时优先读新档位和新奖励
新增 WorldBossTierRewardRuleProviderTest
扩展 WorldBossServiceTest
新增阶段实现结果文档
更新 docs/xiuxian_next_phases_roadmap.md
```

禁止：

```text
不修改世界 Boss 战斗实际伤害登记逻辑
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 RewardService 旧 rewardJson 行为
不删除 world_boss_template.contribution_reward_json
不删除旧 fallback
不迁移 secret_realm_template.entry_cost_json
不新增 HTTP 接口
不修改前端页面
不修改 /api/items/catalog
不修改 ItemCatalogResponse
```

## 四、表和数据映射设计

新增：

```text
world_boss_reward_tier
```

建议字段：

```text
id
boss_template_id
boss_code
tier_code
label
min_damage
min_percent
reward_rule_id
priority
enabled
created_at
updated_at
```

索引和约束：

```text
PRIMARY KEY (id)
UNIQUE KEY uk_world_boss_reward_tier (boss_code, tier_code)
KEY idx_world_boss_reward_tier_boss (boss_code, enabled, priority)
KEY idx_world_boss_reward_tier_rule (reward_rule_id)
```

`reward_rule` 映射：

```text
owner_type = WORLD_BOSS_TIER
owner_id = world_boss_template.id
owner_code = world_boss_template.code + ':' + tier.code
name = world_boss_template.name + tier.label + '奖励'
reward_mode = GRANT_ALL
priority = tier ordinality
enabled = 1
```

`world_boss_reward_tier` 映射：

```text
boss_template_id = world_boss_template.id
boss_code = world_boss_template.code
tier_code = contribution_reward_json[*].code
label = contribution_reward_json[*].label
min_damage = contribution_reward_json[*].minDamage
min_percent = contribution_reward_json[*].minPercent
reward_rule_id = reward_rule.id
priority = tier ordinality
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

## 五、Flyway 回填策略

新增：

```text
V75__world_boss_tier_reward_rule.sql
```

回填规则：

```text
只处理 enabled=1 的 world_boss_template。
只处理 contribution_reward_json 为 array 的模板。
只为还没有 WORLD_BOSS_TIER reward_rule 的 bossCode:tierCode 创建规则。
只插入还不存在的 world_boss_reward_tier。
只插入不存在的默认 reward_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新规则。
不删除 world_boss_template.contribution_reward_json。
```

新增配置开关：

```text
reward.world-boss-tier.enabled=false
```

ID 段建议：

```text
reward_rule.id：7540000000000000000 + ROW_NUMBER()
world_boss_reward_tier.id：7550000000000000000 + ROW_NUMBER()
reward_rule_item.id：7560000000000000000 + ROW_NUMBER()
```

## 六、切换策略

WorldBossService 读取档位顺序：

```text
if reward.world-boss-tier.enabled=true
   and enabled world_boss_reward_tier exists for bossCode:
       使用 world_boss_reward_tier 计算 eligible / best tier
else:
       使用旧 contribution_reward_json
```

WorldBossService 发放顺序：

```text
if selected tier comes from world_boss_reward_tier
   and enabled WORLD_BOSS_TIER reward_rule exists
   and provider can build non-empty targets:
       RewardGrantExecutor.grant(new RewardGrantCommand(...))
else:
       RewardService.grant(playerId, legacy tier.rewardJson(), "WORLD_BOSS", spawnId + ":" + tier.code())
```

`RewardGrantCommand`：

```text
playerId = 当前玩家
sourceType = WORLD_BOSS
sourceId = spawnId + ':' + tierCode
reason = 世界 Boss 贡献档位奖励
targets = reward_rule_item 转换结果
```

追踪字段：

```text
RewardGrantTargetCommand.dropOwnerType = WORLD_BOSS_TIER
dropOwnerId = world_boss_template.id
dropOwnerCode = bossCode + ':' + tierCode
sourceRuleId = reward_rule.id
sourceRuleItemId = reward_rule_item.id
sourceDropMode = reward_rule.reward_mode
```

## 七、验证方式

后端测试：

```bash
cd backend
mvn -q -Dtest=WorldBossTierRewardRuleProviderTest test
mvn -q -Dtest=WorldBossServiceTest test
mvn test
```

前端验证：

```bash
cd frontend
npm run build
```

真实 MySQL 8.4 Flyway：

```text
V75 在独立验证库执行成功。
world_boss_reward_tier 有数据。
reward_rule WHERE owner_type='WORLD_BOSS_TIER' 有数据。
reward_rule_item 覆盖 STAT/EXP、CURRENCY/SPIRIT_STONE、ITEM。
未知 ITEM code 查询为空或输出数据清理项。
reward.world-boss-tier.enabled=false 默认写入 game_config。
```

行为验证：

```text
开关 false：世界 Boss claim 继续走旧 RewardService.grant(contribution_reward_json tier.reward)。
开关 true + 新档位/规则存在：claim 走 RewardGrantExecutor。
开关 true + 新档位不存在：fallback 旧 contribution_reward_json。
开关 true + 新档位存在但 reward_rule 缺失或无 targets：fallback 旧 rewardJson。
贡献档位最佳档选择与旧 minDamage/minPercent 行为一致。
战斗伤害登记、挑战次数、贡献累计不变。
```

## 八、风险点

```text
world_boss_template.contribution_reward_json 同时承载档位条件和奖励，4.7-C 必须拆开建模。
WorldBossService.buildCurrent() 展示 rewardJson 仍是旧响应结构，4.7-C 不改前端契约。
新档位启用但旧 JSON 缺少同 code 时，fallback 能力会变弱，需要记录数据清理项。
RewardGrantTargetCommand 的 dropOwner/sourceDropMode 命名仍沿用既有契约，在 reward_rule 场景语义略有偏差。
```

## 九、完成后进入下一阶段的条件

```text
V75 在真实 MySQL 8.4 通过。
WORLD_BOSS_TIER reward_rule 覆盖 contribution_reward_json。
world_boss_reward_tier 覆盖 code / label / minDamage / minPercent。
reward.world-boss-tier.enabled=false 时旧链路行为不变。
开关 true 且规则存在时新链路发放结果与旧 contribution_reward_json 等价。
fallback 可用。
WorldBossService 战斗登记逻辑未修改。
mvn test 通过。
npm run build 通过。
禁止范围无非本阶段新增 diff。
```

完成 4.7-C 后，再单独规划：

```text
4.7-D 或 4.8 前置：secret_realm_template.entry_cost_json -> cost_rule
```
