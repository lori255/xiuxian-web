# 本地开发与文件整理

本文档记录本地目录约定、启动方式、配置项和常见问题。根 README 面向快速入口，本文件面向日常开发和接手整理。

## 目录职责

- `backend/`：Spring Boot 后端主工程，业务代码位于 `src/main/java/com/xiuxian/game`。
- `backend/src/main/resources/db/migration/`：Flyway 实际执行的数据库迁移脚本，是当前后端启动时使用的迁移源。
- `backend/src/main/resources/db/schema.sql`、`backend/src/main/resources/db/data.sql`：后端资源目录中的 schema 和种子数据。
- `database/`：早期独立数据库脚本和历史迁移存档；新增运行迁移优先放入后端 Flyway 目录。
- `frontend/`：Vue 3 前端工程，页面在 `src/views`，复用组件在 `src/components`，接口类型和请求封装在 `src/services/api.ts`。
- `artifacts/current/`：当前开发计划和玩法路线图。
- `artifacts/design/`：UI、交互和视觉方案。
- `artifacts/foundation/`：架构、环境、目录和本地开发说明。
- `artifacts/archive/`：被新计划覆盖但仍有参考价值的历史文档。

## 忽略的本地产物

以下文件或目录是本地生成内容，已在 `.gitignore` 中忽略：

- `backend/target/`：Maven 默认构建输出。
- `backend/target-local/`：本地自定义构建输出或临时打包产物。
- `frontend/node_modules/`：前端依赖安装目录。
- `frontend/dist/`：前端构建输出。
- `.vscode/`、`.idea/`、`*.iml`：本地 IDE 配置。
- `.env`、`.env.*`：本地环境变量和密钥。
- `.tools/`、`.antigravitycli/`：本地工具目录。

整理仓库时不要把这些目录加入版本控制。需要清理磁盘空间时，可以在确认没有未保存产物后删除这些忽略目录，再按启动流程重新生成。

## 后端启动

环境要求：

- Java 17
- Maven 3.9+
- MySQL 8
- Redis

启动命令：

```bash
cd backend
mvn spring-boot:run
```

后端默认监听 `http://localhost:8080`。应用会读取仓库根目录 `.env` 或 `backend/.env`，常用配置如下：

```properties
MYSQL_HOST=localhost
MYSQL_PORT=3306
MYSQL_DATABASE=xiuxian_game
MYSQL_USERNAME=root
MYSQL_PASSWORD=root
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=
REDIS_DATABASE=0
JWT_SECRET=change-me-to-a-strong-secret-before-production
```

启动时 Flyway 会执行 `classpath:db/migration` 下的迁移脚本。当前迁移源在 `backend/src/main/resources/db/migration/`。

## 前端启动

环境要求：

- Node.js 20+
- npm 10+

启动命令：

```bash
cd frontend
npm install
npm run dev
```

前端默认监听 `http://localhost:5173`，并代理：

- `/api` -> `http://127.0.0.1:8080`
- `/ws` -> `http://127.0.0.1:8080`

## 主要 API 分组

- `/api/auth`：注册、登录。
- `/api/player`：当前角色、功法兼容接口。
- `/api/skills`：功法列表、学习、装备、卸下、升级。
- `/api/equipment`：装备列表、穿戴、卸下、自动穿戴、强化、修理、出售。
- `/api/cultivation`：修炼状态、开始修炼、结算、突破。
- `/api/world`：区域、地图、节点图、移动、行动、今日世界状态、纪事。
- `/api/explore`：探索状态、开始探索、情报、事件选择、事件链、秘境。
- `/api/battle`：NPC 开战、战前评估、推演、战斗房间、行动、历史。
- `/api/inventory`：背包、使用、穿戴、强化、修理、出售。
- `/api/goals`：今日目标、任务领取、推荐行动、目标列表。
- `/api/long-tasks`：派遣任务列表、开始、领取、取消。
- `/api/facilities`：设施列表、解锁、升级。
- `/api/sects`：宗门、加入、退出、任务、资源点、商店。
- `/api/market`：挂单、我的挂单、目录、价格信号、求购、成交、取消。
- `/api/achievements`、`/api/titles`：成就和称号。
- `/api/records`、`/api/rankings`、`/api/social`、`/api/meta`、`/api/admin/resources`：复盘、排行、传闻、元数据和后台资源。

## WebSocket

后端 STOMP 入口为 `/ws`，前端通过 SockJS 连接并订阅：

- `/user/queue/events`：玩家私有实时事件。
- `/topic/events`：公共实时事件。
- `/user/queue/battle/{roomId}`：指定战斗房间推送。
- `/topic/market`：坊市公共事件。

## 常见启动问题

### 后端数据库连接失败

现象：

```text
Unable to obtain connection from database: Communications link failure
```

处理：

- 确认 MySQL 已启动。
- 确认 `.env` 中 `MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_DATABASE`、`MYSQL_USERNAME`、`MYSQL_PASSWORD` 正确。
- 确认当前运行环境允许访问 MySQL 端口。
- 确认目标库存在，Flyway 只负责迁移表结构，不负责创建 MySQL database。

### 前端端口或监听失败

现象：

```text
Error: listen EPERM: operation not permitted 0.0.0.0:5173
```

处理：

- 在受限沙箱中运行时，需要提升本地监听权限，或临时改用允许绑定的 host。
- 普通本机开发优先直接执行 `npm run dev`。
- 如果是端口占用，改用 `npm run dev -- --port 5174`。

### Redis 连接失败

处理：

- 确认 Redis 已启动。
- 检查 `.env` 中 `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`、`REDIS_DATABASE`。

## 当前工作区整理建议

当前仓库业务面较宽，迁移脚本和测试文件数量多。整理时按以下顺序处理风险最低：

1. 先更新 `README.md` 和 `artifacts/README.md`，保证入口文档能反映当前实现。
2. 新增运行手册、架构说明、设计方案时放入 `artifacts/foundation/`、`artifacts/current/` 或 `artifacts/design/`。
3. 新增数据库运行迁移统一放入 `backend/src/main/resources/db/migration/`。
4. 不移动已有 Java 包、Vue 页面和 Flyway 迁移脚本，除非先跑通后端测试和数据库迁移。
5. 不提交 `target`、`dist`、`node_modules`、`.env`、IDE 配置。
