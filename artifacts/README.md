# Artifacts 文档索引

本文档目录用于沉淀项目规划、玩法设计、UI 方案和历史任务。当前开发以 `current/` 为准，其余目录作为参考或归档。

## 当前执行

- [V3 开发计划](current/version_3_plan.md)
  - 当前主路线图。
  - 覆盖今日目标、背包、探索、奖励、装备、功法、世界事件、宗门、排行榜等阶段。
- [外部攻略融合建议](current/external_guide_integration.md)
  - 用户提供的大型修仙攻略拆解。
  - 标记哪些机制适合当前项目吸收，哪些应延后或不做。
- [下一阶段开发计划](current/next_phase_development_plan.md)
  - 从深度玩家和系统架构师视角审视当前代码与玩法。
  - 明确下一阶段优先修复的问题、系统改造和验收标准。
- [深度玩法总体规划](current/deep_gameplay_roadmap.md)
  - 参考 dao、dao-vector 和 zhutianxiuxian 后形成的新长期路线图。
  - 按整体目标、阶段计划、细化任务和验收标准拆分后续玩法深度建设。

## 设计参考

- [前端 V2 重设计计划](design/frontend_v2_redesign.md)
  - 当前前端摸鱼后台风格的优化方向。
  - 包含首页、战斗、角色、背包等页面设计原则。
- [UI 设计原型](design/ui_design_preview.md)
  - 早期“伪装企业系统”的 UI 概念。
  - 作为视觉风格参考，不作为最新需求源。

## 基础架构

- [架构设计文档](foundation/implementation_plan.md)
  - 项目基础技术栈和模块设计。
  - 包含 Spring Boot、Vue、MySQL、Redis、WebSocket 等整体架构。
- [本地开发与文件整理](foundation/local_development.md)
  - 本地目录职责、忽略产物、启动流程、API 分组和常见启动问题。
  - 作为日常接手项目、清理本地文件和排查启动失败的入口。

## 历史归档

- [V2 规划](archive/version_2_plan.md)
  - 第二版规划，已被 V3 计划覆盖。
- [MVP 任务清单](archive/task.md)
  - 初始 MVP 开发任务记录，大部分已完成。

## 使用规则

- 新的主开发计划放在 `current/`。
- UI/交互方案放在 `design/`。
- 架构和基础技术说明放在 `foundation/`。
- 已被新计划覆盖但仍有参考价值的文档放在 `archive/`。
- 不要在多个文件重复维护同一份任务清单；当前实现优先参考 `current/version_3_plan.md`。
- 本地启动、目录整理、忽略文件和排障信息统一维护在 `foundation/local_development.md`。
