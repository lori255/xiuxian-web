# Xiuxian Web

文字版修仙 MMO Web 项目。当前代码已经从初始 MVP 扩展到 V3 玩法闭环：账号、角色、修炼、探索、斗法、秘境、背包装备、功法、副业、坊市、宗门、设施、派遣、成就、世界状态、纪事和排行榜。

## 项目结构

- `backend/` Spring Boot 3.2 模块化单体后端。
- `frontend/` Vite + Vue 3 + TypeScript 前端。
- `database/` 早期数据库 schema、初始数据和增量脚本存档。
- `backend/src/main/resources/db/migration/` 后端实际运行的 Flyway 迁移脚本。
- `artifacts/` 需求、架构、玩法规划、UI 方案和整理文档。

## 技术栈

- 后端：Java 17、Spring Boot 3.2、MyBatis-Plus、MySQL 8、Redis、Flyway、STOMP WebSocket。
- 前端：Node.js 20+、Vue 3、Vite、TypeScript、Vue Router、SockJS、STOMP、Lucide icons。
- 默认端口：后端 `8080`，前端 `5173`。

## 本地启动

后端需要 Java 17、Maven、MySQL 8、Redis。后端启动时会读取仓库根目录 `.env` 或 `backend/.env`，用于覆盖 `MYSQL_*`、`REDIS_*`、`JWT_SECRET`、`JWT_ACCESS_TOKEN_MINUTES` 等配置。

```bash
cd backend
mvn spring-boot:run
```

前端需要 Node.js 20+。

```bash
cd frontend
npm install
npm run dev
```

前端默认代理 `/api` 和 `/ws` 到 `http://127.0.0.1:8080`。WebSocket STOMP 入口为 `/ws`。

## Docker 打包

仓库根目录提供单镜像 `Dockerfile`：先用 Node 构建前端，再把 `frontend/dist` 打进 Spring Boot 静态资源，最终镜像只运行后端 jar 并暴露 `8080` 一个端口。构建依赖默认使用国内源：基础镜像走 DaoCloud 镜像地址，NPM 走 `registry.npmmirror.com`，Maven 走阿里云公共仓库。

```bash
cp .env.example .env
# 编辑 .env，至少替换 JWT_SECRET、MYSQL_PASSWORD、MYSQL_ROOT_PASSWORD
docker compose up -d --build
```

如果本机使用旧版 Compose，也可以将命令替换为 `docker-compose up -d --build`。只构建前后端单镜像时可运行：

```bash
docker build -t xiuxian-web:latest .
```

默认 compose 只映射应用端口：

- Web/API/WebSocket：`http://localhost:8080`
- MySQL 和 Redis 仅供容器内访问，不暴露宿主端口。

`docker-compose.yml` 会读取仓库根目录 `.env`。数据库地址、Redis 地址、账号密码、JWT、登录限流和宿主映射端口都从 `.env` 读取；使用 compose 内置 MySQL/Redis 时，`MYSQL_HOST` 应为 `mysql`，`REDIS_HOST` 应为 `redis`。生产部署前请替换 `.env` 里的 `JWT_SECRET`、`MYSQL_PASSWORD` 和 `MYSQL_ROOT_PASSWORD`。`JWT_SECRET` 至少需要 32 字节；`JWT_ACCESS_TOKEN_MINUTES` 可覆盖访问令牌有效期，默认 10080 分钟。

## 主要模块

- 账号与安全：注册、登录、JWT、登录限流、WebSocket 鉴权。
- 玩家成长：角色面板、离线修炼、突破、修炼路线、功法学习和升级。
- 行动玩法：世界地图、节点移动、探索事件、事件链、NPC 斗法、秘境推进。
- 资产闭环：背包、奖励记录、丹药、装备、穿戴、强化、修理、出售。
- 长线系统：今日目标、推荐行动、成就称号、宗门任务、设施、派遣任务。
- 经济与社交：坊市挂单、求购、价格信号、传闻卡片、排行榜。
- 运营辅助：资源目录后台、代码标签元数据、世界纪事。

## 文档入口

- [文档索引](artifacts/README.md)
- [本地开发与文件整理](artifacts/foundation/local_development.md)
- [V3 开发计划](artifacts/current/version_3_plan.md)
- [下一阶段开发计划](artifacts/current/next_phase_development_plan.md)
- [深度玩法总体规划](artifacts/current/deep_gameplay_roadmap.md)

## 本地文件约定

以下目录是本地生成产物，已在 `.gitignore` 中忽略，不需要提交：

- `backend/target/`
- `backend/target-local/`
- `frontend/node_modules/`
- `frontend/dist/`
- `.vscode/`
- `.env`

当前工作区可能包含大量未提交业务改动和新增迁移脚本。整理文件时优先更新文档和索引，避免移动、删除或回滚这些业务文件。
