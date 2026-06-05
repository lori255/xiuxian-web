# 周本与世界 Boss 开发计划

## 目标定位

周本和世界 Boss 都属于周期性高价值 PvE 内容，但目标不同：

- 周本：个人或小队周期挑战，按周重置，强调稳定收益、阶段推进、首通和周清奖励。
- 世界 Boss：全服公共事件，按时间刷新，强调公共血条、伤害贡献、贡献档奖励和击杀公告；贡献榜只做展示，不参与发奖。

第一期建议先做“单人周本 + 全服世界 Boss”。暂不做组队，避免过早引入匹配、房间、掉线、协作出招、分赃和实时同步复杂度。

## MVP 范围

### 周本

- 每周每个玩家对每个周本有固定领奖次数。
- 周本模板按境界开放，例如练气、筑基、金丹三个难度。
- 玩法结构复用秘境/事件链思路：入口、阶段行动、战斗节点、最终奖励。
- 同一周同一副本主奖励只能领取一次。
- 已领取后允许低收益复刷或只读复盘，第一期可先只支持复盘。
- 奖励以强化材料、突破辅助材料、稀有装备胚子、称号进度为主。

### 世界 Boss

- 系统按固定周期生成当前 Boss。
- Boss 有总血量、剩余血量、状态和结束时间。
- 玩家点击“出手”造成一次结算伤害，有短冷却。
- 记录玩家贡献伤害和最后攻击时间。
- Boss 被击杀或过期后进入结算状态。
- 参与玩家按累计伤害贡献领取对应档位奖励，贡献榜只用于展示参与情况。
- Boss 出现和被击杀时写入世界纪事，并通过实时事件广播。

## 数据模型

### 周本表

`weekly_dungeon_template`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| code | 副本代码 |
| name | 副本名 |
| min_realm | 最低境界 |
| recommended_power | 推荐战力 |
| stage_json | 阶段配置 |
| reward_json | 周清主奖励 |
| replay_reward_json | 复刷奖励，第一期可为空 |
| enabled | 是否启用 |

`player_weekly_dungeon_run`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| player_id | 玩家 |
| template_code | 周本代码 |
| week_start | 周期起始日期 |
| status | RUNNING / CLEARED / FAILED / ABANDONED |
| current_stage | 当前阶段 |
| state_json | 运行状态 |
| created_at / updated_at | 时间 |

`player_weekly_dungeon_reward`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| player_id | 玩家 |
| template_code | 周本代码 |
| week_start | 周期起始日期 |
| reward_type | CLEAR / RANK / BONUS |
| claimed | 是否领取 |
| claimed_at | 领取时间 |

建议唯一索引：

- `uk_weekly_reward_player_template_week_type(player_id, template_code, week_start, reward_type)`

### 世界 Boss 表

`world_boss_template`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| code | Boss 代码 |
| name | Boss 名称 |
| realm | 境界 |
| max_hp | 基础总血量 |
| attack | 攻击 |
| defense | 防御 |
| schedule_json | 刷新周期 |
| contribution_reward_json | 贡献档奖励配置 |
| enabled | 是否启用 |

`world_boss_spawn`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| boss_code | Boss 代码 |
| status | PENDING / ACTIVE / DEFEATED / EXPIRED |
| max_hp | 本次总血量 |
| remaining_hp | 剩余血量 |
| started_at | 开始时间 |
| ends_at | 结束时间 |
| defeated_at | 击杀时间 |
| killer_player_id | 最后一击玩家 |

`world_boss_contribution`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| spawn_id | Boss 实例 |
| player_id | 玩家 |
| damage | 总贡献伤害 |
| attack_count | 出手次数 |
| last_attack_at | 最近出手 |
| reward_claimed | 是否领取奖励 |
| claimed_tier | 已领取贡献档 |
| reward_claimed_at | 领取时间 |

`world_boss_attack_log`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| spawn_id | Boss 实例 |
| player_id | 玩家 |
| damage | 本次伤害 |
| boss_remaining_hp | 攻击后剩余血量 |
| created_at | 时间 |

关键索引：

- `idx_world_boss_spawn_status_ends(status, ends_at)`
- `uk_world_boss_contribution_spawn_player(spawn_id, player_id)`
- `idx_world_boss_contribution_rank(spawn_id, damage)`

## 后端接口

### 周本接口

- `GET /api/weekly-dungeons`
  - 返回可挑战副本、本周状态、是否已领取、重置时间。
- `POST /api/weekly-dungeons/{code}/start`
  - 开始或恢复本周副本。
- `POST /api/weekly-dungeons/runs/{runId}/action`
  - 推进阶段行动。
- `POST /api/weekly-dungeons/runs/{runId}/claim`
  - 领取周清奖励，必须幂等。

### 世界 Boss 接口

- `GET /api/world-boss/current`
  - 返回当前 Boss、公共血条、剩余时间、我的贡献、排行榜前列、领奖状态。
- `POST /api/world-boss/{spawnId}/attack`
  - 玩家出手一次，结算伤害和冷却。
- `POST /api/world-boss/{spawnId}/claim`
  - 按累计伤害贡献领取最高可得贡献档奖励。
- `GET /api/world-boss/{spawnId}/rankings`
  - 查看贡献榜，排行只展示不发奖。

## 并发与幂等

世界 Boss 扣血必须使用原子 SQL，避免并发打出负血：

```sql
UPDATE world_boss_spawn
SET remaining_hp = GREATEST(0, remaining_hp - :damage)
WHERE id = :spawnId
  AND status = 'ACTIVE'
  AND remaining_hp > 0;
```

击杀结算必须只执行一次：

```sql
UPDATE world_boss_spawn
SET status = 'DEFEATED',
    defeated_at = CURRENT_TIMESTAMP,
    killer_player_id = :playerId
WHERE id = :spawnId
  AND status = 'ACTIVE'
  AND remaining_hp = 0;
```

奖励领取必须用唯一键或状态条件保护：

- 周本：同一 `player_id + template_code + week_start + reward_type` 只能领取一次。
- 世界 Boss：同一 `spawn_id + player_id` 只能领取一次贡献档奖励，领取时记录 `claimed_tier`。

## 数值原则

### 周本

- 难度略高于普通秘境，但不应依赖极端掉落。
- 每周奖励稳定，形成固定回流动力。
- 核心产出建议放在强化材料、突破辅助材料、专属装备胚子、称号进度。
- 境界越高，周本越强调阶段选择和失败代价。

### 世界 Boss

- 贡献奖励门槛低，避免玩家参与后无收益。
- 不按排名发奖，避免强者滚雪球；贡献榜只展示荣誉和参与情况。
- 贡献奖励建议按累计伤害分层：
  - 参与：造成任意伤害
  - 协战：达到 Boss 总血量 0.5%
  - 主力：达到 Boss 总血量 2%
  - 重创：达到 Boss 总血量 5%
  - 斩魔：达到 Boss 总血量 10%
- Boss 血量应按活跃人数预估动态配置，第一期可先使用固定血量。

## 前端设计

### 周本页面

入口建议放在“行动”或“记录/挑战”模块。

页面结构：

- 顶部：本周剩余次数、重置时间、推荐副本。
- 副本列表：境界要求、推荐战力、主要掉落、状态。
- 运行面板：当前阶段、行动按钮、风险提示、奖励预览。
- 结算区：本周已领取、可领取、失败复盘。

### 世界 Boss 页面

入口建议放在“世界”模块。

页面结构：

- 顶部：Boss 名称、境界、状态、剩余时间。
- 主体：大号公共血条、你的累计伤害、可领取贡献档。
- 主按钮：出手，冷却中显示倒计时。
- 贡献榜：前列玩家、我的排名。
- 奖励区：当前贡献档、下一档差距、可领取、已领取。
- 公告区：Boss 出现、击杀、最后一击。

## 与现有系统的接入点

- `WorldService` / 世界纪事：记录 Boss 出现、击杀和周本首通。
- `RealtimeEventService`：广播 Boss 状态变化、击杀、可领奖。
- `RewardService`：统一发放奖励。
- `GoalService`：新增每日/每周目标动作类型，例如 `WEEKLY_DUNGEON_CLEAR`、`WORLD_BOSS_ATTACK`。
- `RankingService`：世界 Boss 贡献榜可独立实现，也可后续接入排行页；不参与奖励结算。
- 管理资源接口：后续把周本模板和 Boss 模板接入 admin resources。

## 开发阶段

### 阶段 1：周期基础

- 增加周起始日期计算工具。
- 增加周期奖励幂等模型。
- 补基础单测：周起始、重复领奖、周期切换。

### 阶段 2：单人周本

- 建表和种子模板。
- 实现周本列表、开始、推进、领取。
- 前端新增周本页面。
- 接入奖励、目标、纪事。

### 阶段 3：世界 Boss

- 建表和种子模板。
- 实现当前 Boss 查询、生成、攻击、贡献榜展示、贡献档领奖。
- 处理并发扣血和唯一击杀结算。
- 前端新增世界 Boss 页面。

### 阶段 4：公告和运营

- 接入实时事件。
- 首页/世界页提示当前活动。
- 管理资源目录支持模板查看和调整。
- 增加基础运营配置：刷新时间、持续时间、冷却秒数。

## 验收标准

- 玩家每周只能领取一次同一周本主奖励。
- 周本跨周后状态正确重置，历史记录仍可查询。
- 世界 Boss 多人同时攻击不会扣成负血。
- 世界 Boss 击杀结算只产生一次。
- 玩家贡献达到门槛后能领取对应贡献档奖励，重复点击不会重复发奖。
- Boss 出现和击杀会产生世界纪事和实时提示。
- 首页或世界页能提示当前有可参与 Boss 或周本可清。
- 前端构建通过，核心服务测试覆盖周期、领奖和并发扣血。
