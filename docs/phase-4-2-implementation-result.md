# 阶段 4.2 实现结果：reward_record 结构化

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/inventory/entity/RewardRecordTarget.java
backend/src/main/java/com/xiuxian/game/inventory/mapper/RewardRecordTargetMapper.java
backend/src/main/resources/db/migration/V68__reward_record_target.sql
docs/phase-4-2-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/reward/service/RewardGrantExecutor.java
backend/src/test/java/com/xiuxian/game/reward/service/RewardGrantExecutorTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V68__reward_record_target.sql
```

## DDL 说明

新增结构化奖励明细表：

```text
reward_record_target
```

字段：

```text
id BIGINT PRIMARY KEY
reward_record_id BIGINT NOT NULL
player_id BIGINT NOT NULL
target_type VARCHAR(32) NOT NULL
target_id BIGINT NULL
target_code VARCHAR(128) NOT NULL
quantity INT NOT NULL
bind_type VARCHAR(32) NULL
source_rule_id BIGINT NULL
source_rule_item_id BIGINT NULL
source_drop_mode VARCHAR(32) NULL
drop_owner_type VARCHAR(32) NULL
drop_owner_id BIGINT NULL
drop_owner_code VARCHAR(128) NULL
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
```

索引：

```text
idx_reward_record_target_record (reward_record_id)
idx_reward_record_target_player_time (player_id, created_at)
idx_reward_record_target_target (target_type, target_code)
idx_reward_record_target_rule (source_rule_id, source_rule_item_id)
```

外键：

```text
fk_reward_record_target_record:
reward_record_target.reward_record_id -> reward_record.id
```

`target_id` 不设置外键，因为 `target_type` 后续会覆盖 `ITEM / CURRENCY / STAT / RESOURCE` 等不同目标类型。

## 核心逻辑说明

`RewardGrantExecutor` 现在双写：

```text
reward_record.reward_json
reward_record_target
```

写入顺序：

```text
1. 校验并发放 ITEM / CURRENCY / STAT。
2. 无有效奖励时返回空 RewardSummary，不写 reward_record，不写 reward_record_target。
3. 有有效奖励时写 reward_record。
4. 基于同一个 reward_record.id 写结构化明细 reward_record_target。
```

结构化明细写入顺序：

```text
STAT/EXP
ITEM
CURRENCY/SPIRIT_STONE
```

`reward_record.reward_json` 继续保留旧字段：

```text
exp
spiritStone
items
currencies
```

并继续在 `items/currencies` 内保留：

```text
sourceRuleId
sourceRuleItemId
sourceDropMode
dropOwnerType
dropOwnerId
dropOwnerCode
```

## 兼容策略

继续保留：

```text
reward_record.reward_json
RecordsService 读取 reward_json
旧 RewardService.grant(rewardJson) 行为
前端记录页旧展示结构
```

原因：

```text
4.2 只建立结构化旁路明细。
旧记录查询和前端展示尚未切换到 reward_record_target。
旧 RewardService.grant(rewardJson) 仍覆盖任务、成就、长任务等未迁移奖励来源。
```

删除条件：

```text
RecordsService 已切换到结构化查询或兼容聚合查询。
前端记录页不再依赖 reward_json 原始结构。
旧 RewardService.grant(rewardJson) 已迁移到 RewardGrantExecutor 或可稳定双写结构化明细。
线上历史记录查询验证完成。
reward_record_target 覆盖新奖励链路并通过审计。
```

## fallback 策略

4.2 不新增业务 fallback。

记录读取仍保持：

```text
RecordsService -> reward_record.reward_json
```

结构化表暂不作为前端查询来源，只作为新 executor 的双写结果和后续查询迁移基础。

## 测试覆盖

新增/补充 `RewardGrantExecutorTest`：

```text
ITEM 奖励写 reward_record_target。
CURRENCY/SPIRIT_STONE 写 reward_record_target。
STAT/EXP 写 reward_record_target。
ITEM + CURRENCY + STAT 写同一个 reward_record 下三条 target。
reward_record_target 保留 sourceRuleId/sourceRuleItemId/sourceDropMode。
reward_record_target 保留 dropOwnerType/dropOwnerId/dropOwnerCode。
空 targets 不写 reward_record，不写 reward_record_target。
未知 targetType / 未知 currency / 非法 quantity 不写 target。
```

TDD 过程：

```text
RED：
mvn -q -Dtest=RewardGrantExecutorTest test
失败原因：RewardRecordTarget / RewardRecordTargetMapper 尚不存在。

GREEN：
新增实体、Mapper、V68 DDL，并让 RewardGrantExecutor 双写结构化明细。
定向测试通过。
```

## 真实 MySQL Flyway 验证

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase42_v68
```

启动命令：

```bash
cd backend
mvn clean

env MYSQL_HOST=127.0.0.1 \
    MYSQL_PORT=3307 \
    MYSQL_DATABASE=xiuxian_game_phase42_v68 \
    MYSQL_USERNAME=xiuxian_it \
    MYSQL_PASSWORD=xiuxian_it_password \
    REDIS_HOST=127.0.0.1 \
    REDIS_PORT=6380 \
    REDIS_PASSWORD= \
    REDIS_DATABASE=0 \
    JWT_SECRET=0123456789abcdef0123456789abcdef \
    SERVER_PORT=18083 \
    timeout 60s mvn -q spring-boot:run
```

Flyway 结果：

```text
Successfully applied 68 migrations to schema `xiuxian_game_phase42_v68`, now at version v68
```

校验 SQL：

```sql
SELECT version, description, success
FROM flyway_schema_history
WHERE version IN ('67','68');

SHOW TABLES LIKE 'reward_record_target';
SHOW INDEX FROM reward_record_target;
SHOW CREATE TABLE reward_record_target;
```

结果：

```text
67 map node drop execution switch success=1
68 reward record target success=1
reward_record_target 表存在
索引存在
外键 fk_reward_record_target_record 存在
```

## 验证命令和结果

定向测试：

```bash
cd backend
mvn -q -Dtest=RewardGrantExecutorTest test
```

结果：

```text
通过。
```

后端完整测试：

```bash
cd backend
mvn test
```

结果：

```text
Tests run: 609, Failures: 0, Errors: 0, Skipped: 9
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

禁止范围检查：

```bash
git diff --name-only -- \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java \
  backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java \
  backend/src/main/java/com/xiuxian/game/inventory/service/RewardService.java \
  backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java \
  backend/src/main/java/com/xiuxian/game/inventory/dto/ItemCatalogResponse.java \
  backend/src/main/java/com/xiuxian/game/inventory/controller/InventoryController.java \
  frontend/src/views/ItemCodexView.vue \
  backend/src/main/java/com/xiuxian/game/records/service/RecordsService.java
```

输出：

```text
backend/src/main/java/com/xiuxian/game/battle/service/BattleRewardResolver.java
backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
```

说明：

```text
BattleRewardResolver 是 3.7/3.8 已存在变更，不是 4.2 新增修改。
WorldMapService 是 4.0/4.1 已存在变更，不是 4.2 新增修改。
RewardService、RecordsService、BattleEngine、/api/items/catalog、ItemCatalogResponse、InventoryController、前端页面未在 4.2 修改。
```

## 未完成事项

```text
RecordsService 尚未切换到 reward_record_target。
前端记录页仍展示 reward_record.reward_json。
旧 RewardService.grant(rewardJson) 尚未双写 reward_record_target。
任务、成就、长任务、秘境等旧 reward_json 奖励来源尚未迁移。
reward_record.reward_json 尚未删除。
```

## 下一阶段建议

进入阶段 4.3：

```text
meta_code_registry 展示字典。
先建立后端 meta 配置表和查询服务。
先让后端返回展示名。
前端旧 format.ts 映射暂时作为 fallback。
稳定后再删除前端硬编码映射。
```
