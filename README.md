# Xiuxian Web

文字版修仙 MMO MVP。当前仓库完成阶段一：Spring Boot 后端骨架、Vue 3 前端骨架、MySQL 初始化脚本和摸鱼主题 UI 基础。

## 目录

- `backend/` Spring Boot 3.2 模块化单体骨架
- `frontend/` Vite + Vue 3 前端项目
- `database/` 数据库 schema 与初始数据脚本
- `database/migrations/` 已有数据库的增量迁移脚本
- `artifacts/` 需求、架构和 UI 原型资料

## 本地启动

后端需要 Java 17、Maven、MySQL 8、Redis。
(JDK 与 Maven 已在当前用户的全局环境变量中配置就绪)

```bash
cd backend
mvn spring-boot:run
```

后端启动时会自动尝试读取仓库根目录 `.env` 或 `backend/.env`，用于覆盖 `MYSQL_*`、`REDIS_*` 等连接配置。

前端需要 Node.js 20+。

```bash
cd frontend
npm install
npm run dev
```

后端默认地址为 `http://localhost:8080`，WebSocket STOMP 入口为 `/ws`。前端默认代理 `/api` 和 `/ws` 到后端。
