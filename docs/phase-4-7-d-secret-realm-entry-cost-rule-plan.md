# 阶段 4.7-D 执行计划：secret_realm_template.entry_cost_json 入场成本规则化

## 一、阶段 4.7-D 目标

阶段 4.7-D 只迁移：

```text
secret_realm_template.entry_cost_json
-> cost_rule / cost_rule_item(owner_type = SECRET_REALM_ENTRY)
```

本阶段把秘境入场成本从旧 JSON 拆到结构化成本规则表，并让 `SecretRealmService.start()` 在开关开启且新规则存在时优先走新成本扣除链路。

本阶段仍保留旧 `entry_cost_json` fallback，不删除旧字段。

## 二、当前 SecretRealmService 入场成本分析

当前入口链路：

```text
SecretRealmService.start()
-> entrySpiritStoneCost(template)
-> objectMapper.readTree(template.entryCostJson).path("spiritStone").asLong(0)
-> PlayerMapper.spendSpiritStone(playerId, spiritStoneCost)
```

当前旧 JSON 结构：

```json
{"spiritStone":12}
```

当前语义：

```text
只支持灵石成本。
成本扣除失败时抛出：灵石不足，无法进入秘境。
扣除成功后发送 player changed 事件。
扣除发生在 consumeAttempt 和 player_secret_run insert 之前。
```

阶段 4.7-D 必须保持：

```text
扣除失败时不消耗探索次数。
扣除失败时不创建 PlayerSecretRun。
成功扣除后仍 consumeAttempt。
成功扣除后仍创建 PlayerSecretRun。
玩家提示仍包含“消耗灵石 X”。
```

## 三、阶段 4.7-D 范围

允许：

```text
新增 cost_rule 表
新增 cost_rule_item 表
新增 CostRule / CostRuleItem entity
新增 CostRuleMapper / CostRuleItemMapper
新增 CostGrantTargetCommand 或 CostConsumeTargetCommand
新增 SecretRealmEntryCostRuleProvider
新增 CostRuleConsumeService 或 CostRuleExecutor
新增 V76__secret_realm_entry_cost_rule.sql
修改 SecretRealmService.start()：新成本规则优先，旧 entry_cost_json fallback
新增/扩展单元测试
新增阶段实现结果文档
更新 docs/xiuxian_next_phases_roadmap.md
```

禁止：

```text
不迁移 sect_task_template.cost_json
不迁移 long_task_template.cost_json
不迁移 secret_realm_template.drop_table_json
不迁移 secret_realm_template.first_clear_reward_json
不迁移 reward_json
不修改 RewardService.grant(rewardJson)
不删除 secret_realm_template.entry_cost_json
不删除旧 fallback
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 WorldMapService
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不修改前端页面
不新增 HTTP 接口
```

## 四、表和数据映射设计

新增：

```text
cost_rule
cost_rule_item
```

`cost_rule` 字段：

```text
id
owner_type
owner_id
owner_code
name
cost_mode
condition_rule_group_id
priority
enabled
created_at
updated_at
```

约束和索引：

```text
PRIMARY KEY (id)
UNIQUE KEY uk_cost_rule_owner (owner_type, owner_code)
KEY idx_cost_rule_owner_enabled (owner_type, owner_code, enabled, priority)
```

`cost_rule_item` 字段：

```text
id
cost_rule_id
target_type
target_id
target_code
quantity
bind_type
condition_rule_group_id
priority
enabled
created_at
updated_at
```

约束和索引：

```text
PRIMARY KEY (id)
KEY idx_cost_rule_item_rule (cost_rule_id, enabled, priority)
KEY idx_cost_rule_item_target (target_type, target_code, enabled)
FOREIGN KEY cost_rule_id -> cost_rule(id)
```

说明：

```text
cost_mode 初始只支持 CONSUME_ALL。
target_type 初始只接入 CURRENCY。
target_code 初始只支持 SPIRIT_STONE。
target_id 对 CURRENCY 为空。
bind_type 为后续 ITEM 成本预留，本阶段为空。
```

## 五、Flyway 回填策略

新增：

```text
V76__secret_realm_entry_cost_rule.sql
```

新增配置开关：

```text
cost.secret-realm-entry.enabled=false
```

回填 `cost_rule`：

```text
owner_type = SECRET_REALM_ENTRY
owner_id = secret_realm_template.id
owner_code = secret_realm_template.code
name = secret_realm_template.name + '入场成本'
cost_mode = CONSUME_ALL
priority = secret_realm_template.id
enabled = 1
```

回填 `cost_rule_item`：

```text
entry_cost_json.spiritStone -> target_type=CURRENCY,target_code=SPIRIT_STONE,quantity=spiritStone
```

回填规则：

```text
只处理 enabled=1 的 secret_realm_template。
只处理 entry_cost_json 为 object 的模板。
只处理 spiritStone > 0 的模板。
只为还没有 SECRET_REALM_ENTRY cost_rule 的 realmCode 创建规则。
只插入不存在的默认 cost_rule_item。
不使用 ON DUPLICATE KEY UPDATE。
不覆盖人工调整过的新规则。
不删除 secret_realm_template.entry_cost_json。
```

ID 段：

```text
cost_rule.id：7600000000000000000 + ROW_NUMBER()
cost_rule_item.id：7610000000000000000 + ROW_NUMBER()
```

## 六、后端模型和执行链路设计

新增 `CostConsumeTargetCommand`：

```java
public record CostConsumeTargetCommand(
        String costOwnerType,
        Long costOwnerId,
        String costOwnerCode,
        String targetType,
        Long targetId,
        String targetCode,
        Integer quantity,
        String bindType,
        Long sourceRuleId,
        Long sourceRuleItemId,
        String sourceCostMode
) {}
```

新增 `SecretRealmEntryCostRuleProvider`：

```text
targetsForEntry(SecretRealmTemplate template)
```

转换规则：

```text
读取 enabled cost_rule(owner_type=SECRET_REALM_ENTRY, owner_code=realmCode)。
读取 enabled cost_rule_item。
跳过空 targetCode、quantity <= 0 的非法条目。
保留 costOwnerType/costOwnerId/costOwnerCode。
保留 sourceRuleId/sourceRuleItemId/sourceCostMode。
```

新增 `CostRuleConsumeService`：

```text
consumeSecretRealmEntry(Long playerId, SecretRealmTemplate template)
-> Optional<CostConsumeSummary>
```

开关：

```text
cost.secret-realm-entry.enabled
```

执行规则：

```text
开关 false：Optional.empty()
无规则或无有效 targets：Optional.empty()
CURRENCY/SPIRIT_STONE：调用 PlayerMapper.spendSpiritStone(playerId, quantity)
未知 targetType：warning + 跳过
未知 currency code：warning + 跳过
quantity <= 0：跳过
如果所有 targets 都被跳过：Optional.empty()
如果扣除失败：抛出 BusinessException("灵石不足，无法进入秘境")
成功：返回 CostConsumeSummary(messages=["消耗灵石 X"])
异常：不吞掉扣除失败；配置/规则异常才 warning 并返回 Optional.empty() 让旧 JSON fallback
```

注意：

```text
本阶段不写 cost_record。
本阶段不新增结构化消费记录表。
后续可在成本链路稳定后补 cost_record / cost_record_target。
```

## 七、SecretRealmService 切换策略

当前：

```text
entrySpiritStoneCost(template)
-> PlayerMapper.spendSpiritStone
-> messages.add("消耗灵石 X")
```

修改后：

```text
CostRuleConsumeService.consumeSecretRealmEntry(playerId, template)
-> Optional.of(summary)：使用新链路 messages，不再读取 entry_cost_json
-> Optional.empty()：fallback 旧 entry_cost_json + PlayerMapper.spendSpiritStone
```

要求：

```text
对外 SecretRealmResponse 不变。
前端无需修改。
扣除失败仍不创建 run、不消耗探索次数。
```

## 八、测试设计

新增 `SecretRealmEntryCostRuleProviderTest`：

```text
enabled SECRET_REALM_ENTRY cost_rule_item 转换为 CostConsumeTargetCommand。
无 enabled cost_rule 时返回空列表。
跳过空 targetCode。
跳过 quantity <= 0。
quantity 保留。
sourceRuleId/sourceRuleItemId/sourceCostMode 保留。
```

新增 `CostRuleConsumeServiceTest`：

```text
开关 false 返回 Optional.empty()。
CURRENCY/SPIRIT_STONE 能调用 PlayerMapper.spendSpiritStone。
扣除成功返回“消耗灵石 X”。
扣除失败抛出“灵石不足，无法进入秘境”。
未知 targetType 被跳过。
未知 currency code 被跳过。
全部非法返回 Optional.empty()。
不调用 RewardService，不写 reward_record。
```

扩展 `SecretRealmServiceRewardRuleTest` 或新增 `SecretRealmServiceCostRuleTest`：

```text
cost_rule 新链路可用时 start() 使用 CostRuleConsumeService，不调用旧 playerMapper.spendSpiritStone。
新链路返回 Optional.empty() 时 fallback 旧 entry_cost_json。
新链路扣除失败时不 consumeAttempt、不 insert run。
```

保留既有 `SecretRealmServiceTest` 默认行为：

```text
默认新成本链路返回 Optional.empty()，旧 entry_cost_json 测试继续通过。
```

## 九、真实 MySQL 验证

执行：

```bash
cd backend
mvn -q -Dtest=SecretRealmEntryCostRuleProviderTest,CostRuleConsumeServiceTest,SecretRealmServiceCostRuleTest,SecretRealmServiceTest test
mvn test

cd frontend
npm run build
```

真实 MySQL 8.4：

```bash
docker exec xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e \
"DROP DATABASE IF EXISTS xiuxian_game_phase47d_v76; CREATE DATABASE xiuxian_game_phase47d_v76 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
MYSQL_HOST=127.0.0.1 \
MYSQL_PORT=3307 \
MYSQL_DATABASE=xiuxian_game_phase47d_v76 \
MYSQL_USERNAME=root \
MYSQL_PASSWORD=xiuxian_it_root_password \
REDIS_HOST=127.0.0.1 \
REDIS_PORT=6380 \
REDIS_PASSWORD= \
REDIS_DATABASE=0 \
SERVER_PORT=0 \
timeout 120s mvn spring-boot:run
```

校验 SQL：

```sql
SELECT installed_rank, version, description, success
FROM flyway_schema_history
WHERE version IN ('75','76')
ORDER BY installed_rank;

SHOW TABLES LIKE 'cost_rule';
SHOW TABLES LIKE 'cost_rule_item';

SELECT COUNT(*)
FROM cost_rule
WHERE owner_type = 'SECRET_REALM_ENTRY';

SELECT COUNT(*)
FROM cost_rule_item item
JOIN cost_rule rule ON rule.id = item.cost_rule_id
WHERE rule.owner_type = 'SECRET_REALM_ENTRY';

SELECT item.target_type, item.target_code, COUNT(*)
FROM cost_rule_item item
JOIN cost_rule rule ON rule.id = item.cost_rule_id
WHERE rule.owner_type = 'SECRET_REALM_ENTRY'
GROUP BY item.target_type, item.target_code;

SELECT config_key, config_value
FROM game_config
WHERE config_key = 'cost.secret-realm-entry.enabled';
```

## 十、风险点

```text
entry_cost_json 当前只有 spiritStone，但 cost_rule_item 预留了 ITEM/其他 targetType，执行器本阶段只支持 CURRENCY/SPIRIT_STONE。
V76 使用 JSON_EXTRACT，不需要 JSON_TABLE 字符串比较，collation 风险低于 V75。
新链路直接扣玩家灵石，不应吞掉余额不足异常，否则会错误 fallback 旧 JSON 并重复语义。
不写消费记录会影响审计完整性，后续需要 cost_record 结构化阶段补齐。
```

## 十一、完成后进入下一阶段的条件

```text
V76 在真实 MySQL 8.4 执行成功。
SECRET_REALM_ENTRY cost_rule / cost_rule_item 回填数量正确。
开关 false 时旧 entry_cost_json fallback 仍可用。
开关 true 且规则存在时 start() 使用新成本链路。
扣除失败不消耗探索次数、不创建 run。
mvn test 通过。
npm run build 通过。
禁止范围无新增修改。
docs/phase-4-7-d-implementation-result.md 已补充。
docs/xiuxian_next_phases_roadmap.md 已更新。
```
