# 阶段 4.3 实现结果：meta_code_registry 展示字典

## 本次修改文件

新增：

```text
backend/src/main/java/com/xiuxian/game/meta/entity/MetaCodeRegistry.java
backend/src/main/java/com/xiuxian/game/meta/mapper/MetaCodeRegistryMapper.java
backend/src/main/java/com/xiuxian/game/meta/dto/MetaCodeOptionVO.java
backend/src/main/java/com/xiuxian/game/meta/service/MetaCodeRegistryService.java
backend/src/main/resources/db/migration/V69__meta_code_registry.sql
backend/src/test/java/com/xiuxian/game/meta/service/MetaCodeRegistryServiceTest.java
backend/src/test/java/com/xiuxian/game/inventory/source/SourcePresentationAssemblerTest.java
docs/phase-4-3-implementation-result.md
```

修改：

```text
backend/src/main/java/com/xiuxian/game/inventory/source/SourcePresentationAssembler.java
backend/src/test/java/com/xiuxian/game/drop/source/DropRuleSourceProviderTest.java
backend/src/test/java/com/xiuxian/game/inventory/service/ItemDetailServiceTest.java
docs/xiuxian_next_phases_roadmap.md
```

## 新增 Flyway 版本号

```text
V69__meta_code_registry.sql
```

## DDL 说明

新增展示字典表：

```text
meta_code_registry
```

字段：

```text
id BIGINT PRIMARY KEY
category VARCHAR(64) NOT NULL
code VARCHAR(128) NOT NULL
name VARCHAR(128) NOT NULL
description VARCHAR(512) NULL
sort_order INT NOT NULL DEFAULT 0
enabled TINYINT NOT NULL DEFAULT 1
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
```

约束和索引：

```text
UNIQUE KEY uk_meta_code_registry_category_code (category, code)
KEY idx_meta_code_registry_category_enabled (category, enabled, sort_order)
KEY idx_meta_code_registry_code (code)
```

本表只承载展示元信息：

```text
code -> name/description/sort_order
```

不承载：

```text
掉落概率
奖励逻辑
境界排序计算
rarity 权重计算
```

## 初始字典范围

V69 初始化以下 category：

```text
SOURCE_TYPE
USAGE_TYPE
ITEM_TYPE
RARITY
REALM
DROP_MODE
TARGET_TYPE
BIND_TYPE
REWARD_SOURCE_TYPE
RECORD_STATUS
ACTION_TYPE
DROP_CHANNEL
```

真实 MySQL 8.4 校验计数：

```text
ACTION_TYPE：12
BIND_TYPE：2
DROP_CHANNEL：3
DROP_MODE：2
ITEM_TYPE：9
RARITY：5
REALM：4
RECORD_STATUS：13
REWARD_SOURCE_TYPE：8
SOURCE_TYPE：5
TARGET_TYPE：4
USAGE_TYPE：2
```

## 核心逻辑说明

新增 `MetaCodeRegistryService`：

```text
name(category, code)
names(category)
namesByCategory(categories)
options(category)
invalidate()
```

服务行为：

```text
只读取 enabled=1 的字典。
按 category/code 查询展示名。
未知 code 回退 code。
options(category) 按 sort_order + code 排序。
使用 60 秒本地缓存，支持 invalidate() 主动失效。
```

`SourcePresentationAssembler` 已改为：

```text
ItemDetailVO.typeName 相关 itemTypeName 优先读 meta_code_registry。
ItemSourceVO.sourceTypeName 优先读 meta_code_registry。
ItemUsageVO.usageTypeName 优先读 meta_code_registry。
meta 缺失时回退 3.1-A 既有中文硬编码。
```

## 兼容策略

本阶段继续保留：

```text
frontend/src/utils/format.ts 前端映射
frontend/src/views/ItemCodexView.vue 旧 sourceTypeLabels
旧 /api/items/catalog
ItemCatalogResponse
DisplayNameService 中 sourceType/status/action 硬编码
```

原因：

```text
4.3 只建立后端展示字典和新模型展示名来源。
ItemCodexView.vue 仍依赖旧 /api/items/catalog。
RecordsService 尚未切到 meta_code_registry。
前端大量页面仍使用 format.ts，不能在本阶段一次性删除。
```

删除条件：

```text
后端相关 VO 均稳定返回 name。
新 /api/codex/items 已替代旧 /api/items/catalog。
ItemCodexView.vue 不再依赖 sourceTypeLabels。
frontend/src/utils/format.ts 对应映射无调用或只作为系统级 fallback。
RecordsService 已切到 meta_code_registry 或结构化展示服务。
npm run build 和 mvn test 通过。
线上展示验证完成。
```

## fallback 策略

```text
meta_code_registry 存在 enabled 记录：返回 name。
meta_code_registry 缺失或返回 code 本身：SourcePresentationAssembler 使用旧中文 fallback。
code 为空：按调用方既有默认文案处理。
```

此 fallback 是迁移期脚手架，最终目标是由 `meta_code_registry` 覆盖稳定展示字典。

## 测试覆盖

新增 `MetaCodeRegistryServiceTest`：

```text
enabled 字典记录可按 category/code 返回 name。
disabled 字典记录不参与展示。
未知 code 返回 code。
names(category) 只返回指定 category 的 enabled 记录。
namesByCategory(...) 按 category 分组返回。
options(category) 按 sort_order 排序。
缓存命中时不重复查询 Mapper。
缓存过期后重新加载 Mapper。
```

新增 `SourcePresentationAssemblerTest`：

```text
SOURCE_TYPE=NPC_DROP 时 sourceTypeName 来自 meta_code_registry。
USAGE_TYPE=ITEM_EFFECT 时 usageTypeName 来自 meta_code_registry。
ITEM_TYPE=PILL 时 typeName 来自 meta_code_registry。
meta 缺失时回退旧中文 fallback。
```

补充测试构造：

```text
DropRuleSourceProviderTest 使用 mock MetaCodeRegistryService 构造 SourcePresentationAssembler。
ItemDetailServiceTest 使用 mock MetaCodeRegistryService 构造 SourcePresentationAssembler。
```

TDD 过程：

```text
RED：
mvn -q -Dtest=MetaCodeRegistryServiceTest,SourcePresentationAssemblerTest test
失败原因：MetaCodeRegistryService / MetaCodeRegistry / MetaCodeRegistryMapper 尚不存在。

GREEN：
新增实体、Mapper、VO、Service、V69 DDL，并把 SourcePresentationAssembler 切到 meta 优先。
定向测试通过。
```

## 真实 MySQL Flyway 验证

执行环境：

```text
Docker MySQL 8.4
数据库：xiuxian_game_phase43_v69
```

创建验证库：

```bash
docker exec xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password -e "
DROP DATABASE IF EXISTS xiuxian_game_phase43_v69;
CREATE DATABASE xiuxian_game_phase43_v69 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON xiuxian_game_phase43_v69.* TO 'xiuxian_it'@'%';
FLUSH PRIVILEGES;"
```

首次启动执行 Flyway：

```bash
cd backend
env MYSQL_HOST=127.0.0.1 \
    MYSQL_PORT=3307 \
    MYSQL_DATABASE=xiuxian_game_phase43_v69 \
    MYSQL_USERNAME=xiuxian_it \
    MYSQL_PASSWORD=xiuxian_it_password \
    REDIS_HOST=127.0.0.1 \
    REDIS_PORT=6380 \
    REDIS_PASSWORD= \
    REDIS_DATABASE=0 \
    JWT_SECRET=0123456789abcdef0123456789abcdef \
    SERVER_PORT=18084 \
    timeout 75s mvn -q spring-boot:run
```

结果：

```text
Successfully applied 69 migrations to schema `xiuxian_game_phase43_v69`, now at version v69
```

首次启动时发现问题：

```text
MetaCodeRegistryService 有生产构造器和测试用 TTL 构造器，Spring 未明确选择构造器。
错误：No default constructor found。
```

修复：

```text
给生产构造器添加 @Autowired。
保留包内测试用 TTL 构造器。
```

复验启动：

```bash
cd backend
env MYSQL_HOST=127.0.0.1 \
    MYSQL_PORT=3307 \
    MYSQL_DATABASE=xiuxian_game_phase43_v69 \
    MYSQL_USERNAME=xiuxian_it \
    MYSQL_PASSWORD=xiuxian_it_password \
    REDIS_HOST=127.0.0.1 \
    REDIS_PORT=6380 \
    REDIS_PASSWORD= \
    REDIS_DATABASE=0 \
    JWT_SECRET=0123456789abcdef0123456789abcdef \
    SERVER_PORT=18084 \
    timeout 25s mvn -q spring-boot:run
```

结果：

```text
Successfully validated 69 migrations。
Current version of schema `xiuxian_game_phase43_v69`: 69。
Schema is up to date. No migration necessary。
Tomcat started on port 18084。
timeout 正常终止进程，退出码 124。
```

校验 SQL：

```sql
SELECT version, description, success
FROM flyway_schema_history
WHERE version IN ('68','69');

SHOW TABLES LIKE 'meta_code_registry';
SHOW INDEX FROM meta_code_registry;

SELECT category, COUNT(*)
FROM meta_code_registry
GROUP BY category
ORDER BY category;

SELECT category, code, name
FROM meta_code_registry
WHERE category IN ('SOURCE_TYPE','ITEM_TYPE','RARITY','REALM')
ORDER BY category, sort_order, code;
```

结果：

```text
68 reward record target success=1
69 meta code registry success=1
meta_code_registry 表存在
PRIMARY / uk_meta_code_registry_category_code / idx_meta_code_registry_category_enabled / idx_meta_code_registry_code 均存在
中文展示名以 utf8mb4 查询正常显示
```

示例数据：

```text
ITEM_TYPE PILL 丹药
RARITY COMMON 凡品
REALM QI_REFINING 练气
SOURCE_TYPE NPC_DROP 怪物掉落
```

## 验证命令和结果

定向测试：

```bash
cd backend
mvn -q -Dtest=MetaCodeRegistryServiceTest,SourcePresentationAssemblerTest,ItemDetailServiceTest,DropRuleSourceProviderTest test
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
Tests run: 621, Failures: 0, Errors: 0, Skipped: 9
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
BattleRewardResolver 是 3.7/3.8 已存在变更，不是 4.3 新增修改。
WorldMapService 是 4.0/4.1 已存在变更，不是 4.3 新增修改。
BattleEngine、RewardService、RecordsService、/api/items/catalog、ItemCatalogResponse、InventoryController、前端页面未在 4.3 修改。
```

## 未完成事项

```text
前端 format.ts 旧映射尚未删除。
ItemCodexView.vue 旧 sourceTypeLabels 尚未删除。
DisplayNameService sourceType/status/action 硬编码尚未切换。
旧 /api/items/catalog 尚未替代。
ItemCatalogResponse / ItemCatalogSourceResponse 尚未删除。
```

## 下一阶段建议

进入阶段 4.4：

```text
codex_entry / player_codex_unlock。
新增 /api/codex/items。
前端 ItemCodexView.vue 切换到新 codex 接口。
旧 /api/items/catalog 标记待废弃，但不删除。
不增强 ItemCatalogResponse。
```
