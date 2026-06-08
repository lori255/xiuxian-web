# 数据库迁移说明

## 迁移策略

本项目使用 **Flyway** 作为唯一的数据库版本管理工具。

- 迁移文件位置：`db/migration/`
- 所有 schema 变更必须通过 Flyway 迁移文件完成
- 启动时自动执行未应用的迁移

## 已废弃的文件

- `schema.sql.deprecated` - 旧的 schema 初始化脚本（已过时，停留在 tile 模型）
- `data.sql.deprecated` - 旧的初始数据脚本（已过时）

这两个文件已被 Flyway 迁移 V1-V48 替代，**不再使用**。保留仅作历史参考。

配置文件 `application.yml` 中已设置 `spring.sql.init.mode: never`，确保这些文件不会被执行。

## 如何添加新的数据库变更

1. 在 `db/migration/` 下创建新的迁移文件
2. 命名格式：`V{版本号}__{描述}.sql`（如 `V49__add_new_feature.sql`）
3. 编写 SQL 变更语句
4. 重启应用，Flyway 会自动应用新迁移

## 注意事项

- ❌ 不要修改已应用的迁移文件（V1-V48）
- ❌ 不要手动修改数据库 schema（会与 Flyway 版本不一致）
- ✅ 所有 schema 变更都通过新的迁移文件
- ✅ 迁移文件应该是幂等的（可以安全重复执行）
