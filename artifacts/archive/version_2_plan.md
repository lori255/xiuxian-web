# 修仙 Web 游戏 V2 规划

> 目标：把当前“能跑通的技术 Demo”升级成“有循环、有策略、有内容密度、界面像产品”的第二个版本。

## 一、现状判断

当前版本已经证明了基础链路：

- 账号注册 / 登录 / JWT
- 角色信息、离线修炼、突破
- NPC 模板、Redis 战斗房间、WebSocket 推送
- Vue 主控台、战斗页、角色详情页

但它的问题也很明确：

- 玩法循环太短：登录后只剩结算、点技能、看日志。
- 战斗策略太薄：技能差异小，缺少冷却、先后手、克制、Buff 持续回合。
- 成长线太单：只有修为、灵石、境界，没有功法升级、装备、丹药、掉落。
- 世界感不足：地图只是列表，NPC 刷新没有事件、资源点、探索收益。
- UI 像数据占位，不像可长期使用的管理系统/摸鱼游戏界面。
- 工程上缺少自动测试、迁移工具、统一错误码、前端状态管理。

V2 不追求“大而全”，重点补齐一个完整可玩的闭环：

> 离线修炼 -> 探索地图 -> 遭遇 NPC -> 回合战斗 -> 获得掉落 -> 升级功法/装备 -> 提升修炼和战斗效率 -> 突破境界 -> 解锁更高地图

---

## 二、V2 范围

### 必做目标

| 模块 | V2 目标 | 验收标准 |
|------|---------|----------|
| 角色成长 | 增加功法升级、属性派生、战力评分 | 玩家能消耗修为/材料提升技能等级，战力实时变化 |
| 物品背包 | 增加物品、掉落、背包、使用丹药 | 战斗后掉落进入背包，丹药可恢复或加 Buff |
| 地图探索 | 区域有资源、风险、探索事件 | 玩家可选择区域探索，触发战斗/采集/奇遇 |
| 战斗策略 | 冷却、Buff 持续、元素克制、自动战斗 | 同一 NPC 用不同技能组合结果不同 |
| NPC 内容 | 普通怪、精英、Boss、商人 | 至少 12 个 NPC 模板，3 类行为策略 |
| 前端体验 | 仪表盘信息密度、战斗反馈、背包/探索页 | 首屏不空，关键操作 2 次点击内完成 |
| 集成质量 | 测试、数据迁移、日志可排查 | 后端核心服务有单元/接口测试，构建一键通过 |

### 暂不做

- 宗门系统完整实现
- 玩家交易市场
- 多服分区
- 复杂反作弊
- 付费系统

---

## 三、产品设计

### 1. 核心玩法循环

```text
登录
  -> 自动结算离线修为/采集收益
  -> 查看当前目标：突破 / 刷材料 / 打 Boss
  -> 选择地图区域探索
  -> 随机事件：
       - 遭遇 NPC 战斗
       - 采集材料
       - 发现临时洞府 Buff
       - 遇到商人
  -> 战斗结算：
       - 修为
       - 灵石
       - 材料/装备/功法残页
  -> 背包使用或强化
  -> 提升战力与修炼速度
```

### 2. 玩家短期目标

- 10 分钟内：创建角色，完成 3 次探索，打赢第一个精英怪。
- 30 分钟内：升级 1 个技能，完成一次突破。
- 1 天内：刷齐一件装备或功法残页。
- 1 周内：挑战区域 Boss，进入筑基地图。

### 3. 数值原则

- 离线收益有上限，避免无限膨胀。
- 探索收益高于纯挂机，但有战斗失败风险。
- 战斗失败不清空资源，只损失少量耐久/气血/探索次数。
- Boss 掉落稀有，但每日挑战次数有限。
- 元素克制只做 20% 左右差异，避免纯猜拳。

---

## 四、后端计划

### 阶段 V2-1：数据模型扩展

新增表：

```sql
item_template(
  id, code, name, item_type, rarity, effect_json, description
)

player_item(
  id, player_id, item_id, quantity, bind_status, created_at, updated_at
)

equipment_template(
  id, code, name, slot, rarity, base_attr_json, set_code, description
)

player_equipment(
  id, player_id, equipment_id, slot, level, attr_json, equipped
)

exploration_record(
  id, player_id, region_id, event_type, result_json, created_at
)

skill_effect(
  id, skill_id, effect_type, value, duration_rounds, trigger_timing
)
```

调整表：

- `skill` 增加 `element_multiplier_json`、`effect_json`
- `battle_record` 增加 `summary_json`、`reward_json`
- `map_region` 增加 `drop_table_json`、`event_table_json`、`entry_cost`
- `npc_template` 增加 `ai_type`、`element`、`boss_flag`

交付物：

- `V2__schema.sql`
- `V2__seed_data.sql`
- 数据字典文档

### 阶段 V2-2：背包与掉落

接口：

- `GET /api/inventory`
- `POST /api/inventory/use`
- `POST /api/equipment/equip`
- `POST /api/equipment/upgrade`

服务：

- `InventoryService`
- `RewardService`
- `EquipmentService`

关键规则：

- 掉落统一走 `RewardService.grant(playerId, rewardTable)`。
- 所有奖励写入 `exploration_record` 或 `battle_record.reward_json`。
- 背包堆叠上限由 `item_template.effect_json` 或固定配置控制。

### 阶段 V2-3：探索系统

接口：

- `GET /api/exploration/regions`
- `POST /api/exploration/start`
- `POST /api/exploration/resolve`
- `GET /api/exploration/history`

事件类型：

| 类型 | 说明 |
|------|------|
| BATTLE | 遭遇 NPC，进入战斗房间 |
| GATHER | 获得材料 |
| BUFF | 获得临时修炼/战斗 Buff |
| MERCHANT | 临时商人，开放购买 |
| EMPTY | 无事发生，少量修为 |

探索应与地图区域绑定：

- 安全区：GATHER / BUFF 多，BATTLE 少
- 野外区：BATTLE 多，掉落好
- 遗迹区：Boss / 稀有残页

### 阶段 V2-4：战斗引擎升级

当前战斗是“请求一次结算一轮”。V2 保留 REST 操作，但内部状态要升级：

```json
{
  "round": 3,
  "phase": "WAITING_ACTION|SETTLING|FINISHED",
  "fighters": [
    {
      "hp": 120,
      "mp": 60,
      "speed": 18,
      "cooldowns": {"1001": 1},
      "buffs": [
        {"code": "SHIELD", "duration": 2, "value": 12}
      ]
    }
  ]
}
```

新增规则：

- 技能冷却
- Buff 持续回合和过期
- 速度决定先后手
- 元素克制：金木水火土雷
- 自动战斗配置：保守 / 均衡 / 激进
- Boss 技能有阶段触发，例如 HP < 50%

接口：

- `POST /api/battle/{roomId}/auto`
- `POST /api/battle/{roomId}/flee`
- `GET /api/battle/history`

### 阶段 V2-5：修炼与突破升级

新增：

- 功法等级影响修炼速度
- 地图 Buff 影响修炼速度
- 丹药提供临时突破成功率
- 突破失败有“内伤”状态，可用丹药恢复

接口：

- `POST /api/skills/{skillId}/upgrade`
- `GET /api/cultivation/plan`
- `POST /api/cultivation/use-breakthrough-item`

验收：

- 升级技能后 `ratePerHour` 变化。
- 使用丹药后突破成功率变化。
- 突破失败后角色状态有可见惩罚和恢复手段。

---

## 五、前端计划

### 信息架构

V2 页面结构：

```text
/login             登录/创建角色
/                 主控制台
/explore           地图探索
/battle/:roomId    战斗房间
/character         角色详情
/inventory         背包与装备
/records           战报与探索记录
```

### 主控制台

目标：从“静态指标卡”升级为“可操作的状态中心”。

内容：

- 角色摘要：境界、战力、状态、在线/离线结算
- 当前目标：下一次突破缺口、推荐地图、推荐操作
- 修炼队列：离线收益、当前 Buff、收益来源拆解
- 世界事件：Boss 刷新、商人出现、区域资源变化
- 快捷操作：结算、突破、去探索、打开背包

### 探索页

布局：

- 左侧区域列表：风险、收益、进入条件
- 中部区域详情：事件概率、可掉落、当前推荐战力
- 右侧探索记录：最近 20 条

交互：

- 选择区域 -> 开始探索 -> 展示事件结果
- 遭遇战斗时自动跳转战斗页
- 采集/奇遇时直接展示奖励

### 战斗页

目标：让战斗结果可读、可判断、可复盘。

内容：

- 双方状态：HP/MP、Buff、冷却
- 技能按钮：冷却态、消耗、克制提示
- 回合时间线：按回合分组
- 自动战斗开关：保守/均衡/激进
- 战斗结束弹窗：奖励、损耗、下一步

### 角色详情页

内容：

- 属性拆解：基础属性、装备加成、Buff 加成
- 功法列表：等级、经验、升级消耗
- 装备槽：武器、防具、饰品、法宝
- 境界树：当前层级、突破条件、成功率

### 背包页

内容：

- 物品筛选：全部、丹药、材料、装备、残页
- 物品详情：效果、来源、可操作按钮
- 装备对比：当前装备 vs 选中装备

---

## 六、UI 设计方向

### 摸鱼主题 V2

仍伪装企业系统，但提升质感：

- 主导航更像后台系统：状态中心、区域巡检、工单处理、资产库、个人档案。
- 表格和列表更密，但不要拥挤。
- 战斗页伪装成“工单应急处理台”。
- 掉落/奖励伪装成“资产入库记录”。
- Boss 刷新伪装成“高优先级事件”。

### 游戏主题预留

不在 V2 完整实现华丽主题，但 CSS token 必须覆盖：

- 背景
- 面板
- 品级色
- Buff 色
- 战斗日志色
- 地图风险色

### 视觉验收

- 1366x768 首屏无需滚动即可看到角色、修炼、推荐操作。
- 移动端 390px 宽不出现文字溢出。
- 战斗页日志区域固定高度滚动，不撑破页面。
- 按钮禁用态、加载态、错误态完整。

---

## 七、工程质量计划

### 后端

测试：

- `AccountServiceTest`
- `CultivationServiceTest`
- `BattleServiceTest`
- `RewardServiceTest`
- `ExplorationServiceTest`
- `ApiSmokeTest`

技术改进：

- 增加 Flyway 或 Liquibase，替代手工执行 SQL。
- 统一错误码：`AUTH_001`、`BATTLE_001`、`ITEM_001`。
- 增加请求日志 traceId。
- JWT 解析改成拦截器，Controller 不再手动读 Header。
- Redis key 集中定义。
- 战斗状态对象增加版本号，避免并发出招覆盖。

### 前端

技术改进：

- 增加 Pinia 管理 auth/player/battle/inventory 状态。
- 增加统一 API client 错误处理。
- 战斗 WebSocket 自动重连和房间恢复。
- 增加 loading skeleton、empty state、toast。
- 增加 Playwright smoke test。

建议依赖：

- `pinia`
- `@vueuse/core`
- `dayjs`
- `zod`
- `@playwright/test`

---

## 八、数据内容计划

### 技能

V2 至少 18 个技能：

- 练气攻击：6 个
- 练气防御/恢复：4 个
- 筑基攻击：4 个
- 控制/Buff：4 个

每个技能包含：

- 元素
- 冷却
- 消耗
- 基础效果
- 升级成长
- 描述

### NPC

V2 至少 12 个 NPC：

- 普通怪 6 个
- 精英怪 3 个
- Boss 2 个
- 商人 1 个

AI 类型：

- `AGGRESSIVE`：优先高伤害
- `DEFENSIVE`：低血量防御/恢复
- `COUNTER`：根据玩家 Buff/元素选择克制
- `BOSS_PHASED`：按血量阶段释放技能

### 地图

V2 至少 8 个区域：

- 安全修炼区 2 个
- 资源区 2 个
- 野外战斗区 2 个
- 遗迹/Boss 区 2 个

---

## 九、里程碑

### V2-M1：数据与背包

- [ ] 数据迁移脚本
- [ ] 物品模板
- [ ] 玩家背包
- [ ] 掉落发放
- [ ] 背包前端页

验收：打 NPC 后奖励进入背包，刷新页面仍存在。

### V2-M2：探索闭环

- [ ] 探索事件表
- [ ] 探索接口
- [ ] 探索页
- [ ] 探索历史
- [ ] 遭遇战斗跳转

验收：选择地图探索，能随机触发采集、Buff、战斗。

### V2-M3：战斗升级

- [ ] 冷却
- [ ] Buff 持续
- [ ] 元素克制
- [ ] 自动战斗策略
- [ ] 战报详情

验收：不同技能顺序会影响胜负和消耗。

### V2-M4：成长深化

- [ ] 技能升级
- [ ] 装备穿戴
- [ ] 丹药使用
- [ ] 突破成功率修正
- [ ] 战力评分

验收：玩家能通过背包和技能升级明显提升探索成功率。

### V2-M5：体验和质量

- [ ] Pinia 状态管理
- [ ] 前端加载/空状态/错误态
- [ ] 后端核心测试
- [ ] Playwright 冒烟测试
- [ ] README 启动与测试文档更新

验收：一键构建、核心流程自动化验证通过。

---

## 十、V2 完成定义

V2 只有在以下证据成立时才算完成：

- 新玩家从注册到完成一次探索战斗不需要人工改数据库。
- 离线修炼、探索收益、战斗奖励、背包使用、技能升级形成闭环。
- 玩家至少有 3 个可理解的成长目标。
- 战斗至少包含冷却、Buff、克制、自动战斗。
- 前端包含主控台、探索、战斗、角色、背包、记录页。
- 后端构建通过，核心服务测试通过。
- 前端构建通过，Playwright 冒烟测试通过。
- 测试库可通过迁移脚本从空库初始化到可玩状态。

