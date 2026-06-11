# 阶段 4.2 执行计划：reward_record 结构化

## 一、阶段 4.2 目标

阶段 4.2 目标：

```text
新增 reward_record_target 结构化明细表，并让 RewardGrantExecutor 双写 reward_json + reward_record_target。
```

本阶段只结构化新链路奖励记录，不切换旧记录查询，不删除 `reward_record.reward_json`。

目标新链路：

```text
RewardGrantExecutor.grant(command)
-> reward_record
-> reward_record_target
```

继续保留：

```text
reward_record.reward_json
RecordsService 读取 reward_json
旧 RewardService.grant(rewardJson) 行为
```

## 二、当前 reward_record / RecordsService 分析

当前 `reward_record` 表：

```text
id BIGINT PRIMARY KEY
player_id BIGINT NOT NULL
source_type VARCHAR(32) NOT NULL
source_id VARCHAR(64) NOT NULL
reward_json JSON NOT NULL
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
INDEX idx_reward_player_time (player_id, created_at)
```

当前实体：

```text
RewardRecord
- id
- playerId
- sourceType
- sourceId
- rewardJson
- createdAt
```

当前写入方：

```text
旧 RewardService.grant(rewardJson, sourceType, sourceId)
新 RewardGrantExecutor.grant(RewardGrantCommand)
```

当前查询方：

```text
RecordsService.appendRewards(...)
```

当前查询行为：

```text
RecordsService 读取 reward_record.reward_json 作为 detailJson。
前端记录页仍消费旧 JSON 明细。
```

阶段 4.2 结论：

```text
只让 RewardGrantExecutor 写结构化 target。
旧 RewardService.grant(rewardJson) 暂不双写，避免解析所有旧 rewardJson 语义。
RecordsService 暂不读新表，避免前端记录页结构变化。
```

## 三、表结构设计

新增：

```text
reward_record_target
```

建议字段：

```text
id
reward_record_id
player_id
target_type
target_id
target_code
quantity
bind_type
source_rule_id
source_rule_item_id
source_drop_mode
drop_owner_type
drop_owner_id
drop_owner_code
created_at
```

索引建议：

```text
PRIMARY KEY (id)
KEY idx_reward_record_target_record (reward_record_id)
KEY idx_reward_record_target_player_time (player_id, created_at)
KEY idx_reward_record_target_target (target_type, target_code)
KEY idx_reward_record_target_rule (source_rule_id, source_rule_item_id)
```

外键策略：

```text
建议对 reward_record_id 使用外键引用 reward_record(id)。
不建议对 target_id 强制外键，因为 target_type 可能是 CURRENCY/STAT。
```

## 四、RewardGrantExecutor 双写设计

新增：

```text
RewardRecordTarget
RewardRecordTargetMapper
```

写入顺序：

```text
1. 发放 ITEM / CURRENCY / STAT。
2. 如果没有有效奖励，仍返回空 RewardSummary，不写 reward_record，不写 reward_record_target。
3. 写 reward_record。
4. 根据已成功发放的 GrantedItem / GrantedCurrency / exp 生成 reward_record_target。
5. 批量或逐条 insert reward_record_target。
```

事务：

```text
RewardGrantExecutor.grant() 已有 @Transactional。
reward_record 和 reward_record_target 应在同一事务内写入。
```

## 五、reward_record JSON 兼容策略

继续保留：

```text
reward_record.reward_json
```

原因：

```text
RecordsService 和前端记录页当前读取 reward_json。
4.2 不切查询，不改前端。
reward_record_target 是新结构化旁路表，先用于验证和后续查询准备。
```

删除条件：

```text
RecordsService 已切换到结构化查询或兼容聚合查询。
前端记录页不再依赖 reward_json 原始结构。
旧 RewardService.grant(rewardJson) 已迁移或可双写结构化 target。
线上历史记录查询验证完成。
```

## 六、后端新增/修改文件清单

预计新增：

```text
backend/src/main/java/com/xiuxian/game/inventory/entity/RewardRecordTarget.java
backend/src/main/java/com/xiuxian/game/inventory/mapper/RewardRecordTargetMapper.java
backend/src/main/resources/db/migration/V68__reward_record_target.sql
docs/phase-4-2-implementation-result.md
```

预计修改：

```text
backend/src/main/java/com/xiuxian/game/reward/service/RewardGrantExecutor.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardGrantExecutorTest.java
docs/xiuxian_next_phases_roadmap.md
```

不预计修改：

```text
RecordsService
RewardService
前端页面
```

## 七、不修改范围

禁止：

```text
不删除 reward_record.reward_json
不修改 RecordsService 查询行为
不修改前端记录页
不修改旧 RewardService.grant(rewardJson) 行为
不修改 BattleEngine
不修改 BattleRewardResolver
不修改 WorldMapService
不修改 /api/items/catalog
不修改 ItemCatalogResponse
不迁移任务、成就、长任务奖励 JSON
```

## 八、测试设计

新增或补充 `RewardGrantExecutorTest`：

```text
ITEM 奖励写 reward_record_target。
CURRENCY/SPIRIT_STONE 写 reward_record_target。
STAT/EXP 写 reward_record_target。
ITEM + CURRENCY + STAT 写同一个 reward_record 下多条 target。
reward_record_target 保留 sourceRuleId/sourceRuleItemId/sourceDropMode/dropOwnerType/dropOwnerId/dropOwnerCode。
空 targets 或全部非法时不写 reward_record_target。
未知 targetType / 未知 currency / 非法 quantity 不写 target。
RewardRecordTargetMapper insert 次数与有效 target 数一致。
```

测试边界：

```text
不启动 Spring。
不连接数据库。
不 mock 旧 RewardService。
```

## 九、真实 MySQL Flyway 验证

由于 4.2 新增 Flyway，必须验证：

```text
V68 在真实 MySQL 8.4 执行成功。
reward_record_target 表存在。
索引存在。
外键存在或按计划不设置外键。
```

建议校验 SQL：

```sql
SHOW TABLES LIKE 'reward_record_target';
SHOW INDEX FROM reward_record_target;
SHOW CREATE TABLE reward_record_target;
```

## 十、风险点

```text
RewardGrantExecutor 当前 insertRewardRecord 不返回 record id，4.2 需要调整为可复用 rewardRecordId。
exp 当前不是 DropRollItemResult，而是 STAT/EXP target，结构化时 target_type=STAT,target_code=EXP。
旧 RewardService 不双写会导致 reward_record_target 只覆盖新 executor 产生的记录，这是阶段边界，需文档化。
如果 reward_record_target 外键过严，历史清理或测试数据可能受影响。
```

## 十一、完成后进入下一阶段的条件

4.2 完成条件：

```text
V68 Flyway 已在真实 MySQL 8.4 验证通过。
RewardGrantExecutor 双写 reward_record + reward_record_target。
reward_json 兼容输出不变。
RecordsService 未修改，旧记录页不受影响。
mvn test 通过。
npm run build 通过。
禁止范围无非预期修改。
```

进入 4.3 的前置条件：

```text
确认 reward_record_target 新表写入稳定。
确认后续是否先切 RecordsService 结构化查询，或按路线进入 meta_code_registry 展示字典。
```
