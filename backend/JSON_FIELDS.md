# JSON 字段字典

本文档记录项目中所有 JSON 类型的数据库列及其对应的 Java 结构。

## 说明

- **表名.列名**：数据库中的列
- **Java 类型**：实体字段类型
- **结构契约**：该 JSON 的结构定义（Java record/class）
- **存储内容**：该 JSON 字段存储的数据结构说明
- **解析器**：负责解析该 JSON 的 Parser 类

## 分类说明

### A 类：配置模板（只读，策划配置）

这类 JSON 存储游戏配置数据，运行期只读，结构复杂多变，适合保留 JSON 格式。

### B 类：玩家状态（可变，运行时数据）

这类 JSON 存储玩家个体状态，会频繁读写。部分字段应考虑拆分为独立列以支持查询。

---

## 世界系统（World）

### A 类：配置模板

#### delve_event_template.choices_json
- **Java 类型**: `String`
- **结构契约**: `List<DelveChoiceSpec>`
- **存储内容**: 探幽事件的选项列表，每个选项包含 id、text、风险、奖励等
- **解析器**: `DelveChoiceParser`
- **结构示例**:
```json
[
  {
    "id": "choice_1",
    "text": "强行突破",
    "risk": 70,
    "rewards": [{"type": "exp", "value": 100}]
  }
]
```

#### map_node.resource_tags_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`（资源标签列表）
- **存储内容**: 地图节点的资源标签，用于标识节点特征
- **解析器**: 手工解析
- **结构示例**: `["矿脉", "灵草"]`

#### map_node.encounter_tags_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`（遭遇标签列表）
- **存储内容**: 地图节点的遭遇标签
- **解析器**: 手工解析
- **结构示例**: `["妖兽", "散修"]`

#### map_node.unlock_rule_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（解锁规则）
- **存储内容**: 节点解锁条件（境界、完成任务等）
- **解析器**: 手工解析

#### map_route.unlock_rule_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（解锁规则）
- **存储内容**: 路线解锁条件
- **解析器**: 手工解析

#### world_state_template.modifier_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（世界状态修改器）
- **存储内容**: 世界状态对游戏的影响（经验加成、掉落加成等）
- **解析器**: 手工解析

### B 类：玩家状态

#### player_node_delve.pending_haul_json
- **Java 类型**: `String`
- **结构契约**: `DelveHaul`
- **存储内容**: 待收取的探幽收获（物品、经验、灵石）
- **解析器**: `WorldMapService.readHaul()`
- **结构示例**:
```json
{
  "exp": 500,
  "spiritStone": 100,
  "items": [{"templateId": "item_001", "quantity": 2}]
}
```

#### player_node_delve.state_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（探幽状态）
- **存储内容**: 探幽进度状态（当前层数、风险值等）
- **解析器**: 手工解析

#### player_node_delve.pending_event_choices_json
- **Java 类型**: `String`
- **结构契约**: `List<DelveChoiceSpec>`
- **存储内容**: 待玩家决策的事件选项
- **解析器**: `DelveChoiceParser`
- **注意**: 依赖 `pending_event_id` 非空，两字段需保持一致性

#### world_chronicle.payload_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（事件载荷）
- **存储内容**: 世界大事件的详细数据
- **解析器**: 手工解析

---

## 探索系统（Exploration）

### A 类：配置模板

#### event_step_template.choices_json
- **Java 类型**: `String`
- **结构契约**: `List<EventChoiceSpec>`
- **存储内容**: 事件步骤的选择项
- **解析器**: 手工解析

#### event_step_template.outcome_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（结果配置）
- **存储内容**: 事件结果（奖励、状态变化）
- **解析器**: 手工解析

#### event_chain_template.route_tags_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`
- **存储内容**: 事件链适用的路线标签
- **解析器**: `EventChainService.parseStringList()`

#### event_chain_template.trigger_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（触发条件）
- **存储内容**: 事件链触发条件
- **解析器**: 手工解析

#### event_chain_template.linked_systems_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`
- **存储内容**: 关联的游戏系统列表
- **解析器**: `EventChainService.parseStringList()`

#### secret_realm_template.entrance_rule_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（入口规则）
- **存储内容**: 秘境入口条件
- **解析器**: 手工解析

#### secret_realm_template.entry_cost_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（进入消耗）
- **存储内容**: 进入秘境的消耗（灵石、物品）
- **解析器**: 手工解析

#### secret_realm_template.drop_table_json
- **Java 类型**: `String`
- **结构契约**: `List<DropSpec>`
- **存储内容**: 秘境掉落表
- **解析器**: `DropTableParser`
- **结构示例**:
```json
[
  {
    "itemTemplateId": "item_001",
    "chance": 0.1,
    "minQuantity": 1,
    "maxQuantity": 3
  }
]
```

#### secret_realm_template.first_clear_reward_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（首通奖励）
- **存储内容**: 首次通关奖励配置
- **解析器**: 手工解析

### B 类：玩家状态

#### player_secret_run.rewards_json
- **Java 类型**: `String`
- **结构契约**: `List<RewardSpec>`
- **存储内容**: 玩家在秘境中获得的奖励快照
- **解析器**: 手工解析
- **注意**: 不可变快照，适合保留 JSON

#### player_event_chain.state_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（事件链状态）
- **存储内容**: 玩家事件链进度状态
- **解析器**: 手工解析

#### player_event_chain.discovered_clues_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`
- **存储内容**: 玩家已发现的线索列表
- **解析器**: 手工解析

#### player_intel.content_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（情报内容）
- **存储内容**: 玩家获得的情报详情
- **解析器**: 手工解析

---

## 战斗系统（Battle）

### B 类：玩家状态

#### battle_record.battle_log_json
- **Java 类型**: `String`
- **结构契约**: `List<BattleLogEntry>`
- **存储内容**: 战斗回合日志（技能释放、伤害、状态变化）
- **解析器**: `BattleService`
- **注意**: 不可变历史快照，适合保留 JSON；但可能极大，需归档策略
- **结构示例**:
```json
[
  {
    "round": 1,
    "actor": "player_123",
    "action": "use_skill",
    "skillId": "skill_001",
    "damage": 150,
    "target": "npc_456"
  }
]
```

#### battle_room_state.room_json
- **Java 类型**: `String`
- **结构契约**: `BattleRoom`
- **存储内容**: 战斗房间完整状态（参与者、HP、回合数等）
- **解析器**: `BattleService`
- **注意**: 每回合整体重写，性能热点；建议活动战斗存 Redis

---

## 背包系统（Inventory）

### A 类：配置模板

#### item_template.effect_json
- **Java 类型**: `String`
- **结构契约**: `List<ItemEffectSpec>`
- **存储内容**: 物品效果配置
- **解析器**: `ItemEffectParser`
- **结构示例**:
```json
[
  {
    "type": "HEAL",
    "value": 500,
    "targetStat": "hp"
  },
  {
    "type": "BUFF",
    "value": 20,
    "durationSec": 3600,
    "targetStat": "attack"
  }
]
```

### B 类：玩家状态

#### reward_record.reward_json
- **Java 类型**: `String`
- **结构契约**: `List<RewardSpec>`
- **存储内容**: 奖励发放记录快照
- **解析器**: 手工解析
- **注意**: 不可变流水，适合保留 JSON

#### player_item_use_log.effect_result_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（使用结果）
- **存储内容**: 物品使用后的效果结果快照
- **解析器**: 手工解析
- **注意**: 不可变流水，适合保留 JSON

---

## 角色系统（Player）

### A 类：配置模板

#### skill.passive_effect_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（被动效果）
- **存储内容**: 技能被动效果配置
- **解析器**: 手工解析

#### skill.upgrade_cost_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（升级消耗）
- **存储内容**: 技能升级所需资源
- **解析器**: 手工解析

#### path_template.bonus_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（路线加成）
- **存储内容**: 修炼路线的属性加成
- **解析器**: 手工解析

#### path_template.exploration_bonus_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（探索加成）
- **存储内容**: 路线的探索相关加成
- **解析器**: 手工解析

#### path_template.combat_style_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（战斗风格）
- **存储内容**: 路线的战斗风格配置
- **解析器**: 手工解析

#### path_template.unlock_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（解锁条件）
- **存储内容**: 路线解锁条件
- **解析器**: 手工解析

#### path_template.battle_hints_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`
- **存储内容**: 战斗准备提示文本列表
- **解析器**: `CultivationPathService.parseJsonArray()`

#### path_template.exploration_hints_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`
- **存储内容**: 探索偏好提示文本列表
- **解析器**: `CultivationPathService.parseJsonArray()`

#### path_template.recommended_actions_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`
- **存储内容**: 推荐行动列表
- **解析器**: `CultivationPathService.parseJsonArray()`

### B 类：玩家状态

#### player_equipment.affix_json
- **Java 类型**: `String`
- **结构契约**: `EquipmentEffect`
- **存储内容**: 装备词缀属性
- **解析器**: `EquipmentEffectParser`
- **结构示例**:
```json
{
  "attack": 50,
  "defense": 30,
  "hp": 200,
  "critical": 5
}
```
- **优化建议**: 若需按词缀查询/统计，考虑提取关键属性为独立列

---

## 长期任务（Long Task）

### A 类：配置模板

#### long_task_template.cost_json
- **Java 类型**: `String`
- **结构契约**: `LongTaskCost`
- **存储内容**: 任务消耗配置
- **解析器**: `LongTaskCostParser`
- **结构示例**:
```json
{
  "spiritStone": 1000,
  "items": [{"templateId": "item_001", "quantity": 5}]
}
```

#### long_task_template.reward_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（奖励配置）
- **存储内容**: 任务奖励配置
- **解析器**: 手工解析

### B 类：玩家状态

#### player_long_task.cost_json
- **Java 类型**: `String`
- **结构契约**: `LongTaskCost`
- **存储内容**: 玩家任务的实际消耗快照
- **解析器**: `LongTaskCostParser`
- **注意**: 快照数据，适合保留 JSON

#### player_long_task.reward_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（奖励快照）
- **存储内容**: 玩家任务的实际奖励快照
- **解析器**: 手工解析
- **注意**: 快照数据，适合保留 JSON

---

## 灵根系统（Spirit Root）

### B 类：玩家状态

#### spirit_root_change_record.cost_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（消耗记录）
- **存储内容**: 灵根变更的消耗快照
- **解析器**: 手工解析
- **注意**: 历史记录，适合保留 JSON

---

## 职业系统（Profession）

### A 类：配置模板

#### recipe_template.input_json
- **Java 类型**: `String`
- **结构契约**: `List<RecipeItemSpec>`（输入材料）
- **存储内容**: 配方所需材料列表
- **解析器**: 手工解析

#### recipe_template.output_json
- **Java 类型**: `String`
- **结构契约**: `List<RecipeItemSpec>`（产出物品）
- **存储内容**: 配方产出物品列表
- **解析器**: 手工解析

#### recipe_template.usage_tags_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`
- **存储内容**: 配方适用场景标签
- **解析器**: 手工解析

#### recipe_template.success_rate_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（成功率配置）
- **存储内容**: 配方成功率计算规则
- **解析器**: 手工解析

### B 类：玩家状态

#### craft_session.input_snapshot_json
- **Java 类型**: `String`
- **结构契约**: `List<RecipeItemSpec>`
- **存储内容**: 炼制时投入材料的快照
- **解析器**: 手工解析
- **注意**: 快照数据，适合保留 JSON

#### craft_session.result_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（炼制结果）
- **存储内容**: 炼制结果快照
- **解析器**: 手工解析
- **注意**: 快照数据，适合保留 JSON

---

## 宗派系统（Sect）

### A 类：配置模板

#### sect_task_template.cost_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（任务消耗）
- **存储内容**: 宗派任务消耗配置
- **解析器**: 手工解析

#### sect_task_template.reward_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（任务奖励）
- **存储内容**: 宗派任务奖励配置
- **解析器**: 手工解析

---

## 成就/进度系统（Progression/Achievement）

### A 类：配置模板

#### daily_task_template.condition_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（完成条件）
- **存储内容**: 日常任务完成条件配置
- **解析器**: 手工解析

#### daily_task_template.reward_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（奖励配置）
- **存储内容**: 日常任务奖励配置
- **解析器**: 手工解析

#### achievement_template.condition_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（达成条件）
- **存储内容**: 成就达成条件配置
- **解析器**: 手工解析

#### achievement_template.reward_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（奖励配置）
- **存储内容**: 成就奖励配置
- **解析器**: 手工解析

#### title_template.attr_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（称号属性）
- **存储内容**: 称号提供的属性加成
- **解析器**: 手工解析

### B 类：玩家状态

#### player_action_log.detail_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（行为详情）
- **存储内容**: 玩家行为的详细数据快照
- **解析器**: 手工解析
- **注意**: 日志数据，适合保留 JSON；但需归档策略

---

## 设施/NPC/世界 BOSS

### A 类：配置模板

#### facility_template.upgrade_cost_json
- **Java 类型**: `String`
- **结构契约**: 按等级的消耗配置
- **存储内容**: 设施各等级升级消耗
- **解析器**: `FacilityConfigParser`

#### facility_template.effect_json
- **Java 类型**: `String`
- **结构契约**: 按等级的效果配置
- **存储内容**: 设施各等级效果加成
- **解析器**: `FacilityConfigParser`

#### npc_template.skills_json
- **Java 类型**: `String`
- **结构契约**: `List<String>`（技能 ID 列表）
- **存储内容**: NPC 拥有的技能列表
- **解析器**: `BattleService`

#### npc_template.decision_tree_json
- **Java 类型**: `String`
- **结构契约**: `Map<String, Object>`（决策树）
- **存储内容**: NPC AI 决策树配置
- **解析器**: 手工解析

#### npc_template.drop_table_json
- **Java 类型**: `String`
- **结构契约**: `List<DropSpec>`
- **存储内容**: NPC 掉落表
- **解析器**: `DropTableParser`

#### world_boss_template.contribution_reward_json
- **Java 类型**: `String`
- **结构契约**: `List<ContributionRewardSpec>`
- **存储内容**: 世界 BOSS 贡献奖励阶梯
- **解析器**: 手工解析

---

## 优化建议

### 短期（立即可做）

1. **为每个 JSON 列补全结构注释**：在数据库 COMMENT 中指向对应的 Java record 类名
2. **统一解析工具**：提取 `JsonCodec` 工具类，替换散落的手工解析
3. **健壮性检查**：确保所有 JSON 解析都有 try-catch 或降级处理

### 中期（逐步迁移）

1. **引入 TypeHandler**：A 类模板表迁移到 `JacksonTypeHandler`，实体字段改为强类型对象
2. **拆分高频字段**：B 类中需要查询/统计的字段，提取为独立关系列
3. **战斗状态优化**：活动战斗的 `room_json` 移入 Redis，结束时一次性落库

### 长期（架构优化）

1. **Schema 版本管理**：为 JSON 字段引入 schema 版本号，支持平滑演进
2. **生成列索引**：对确需按内容查询的 JSON 列，添加 MySQL 生成列 + 索引
3. **归档策略**：为大 JSON 日志表（battle_log、action_log）建立分区或归档机制

---

## 相关文件

- **Parser 类目录**: `backend/src/main/java/com/xiuxian/game/*/service/*Parser.java`
- **实体类目录**: `backend/src/main/java/com/xiuxian/game/*/entity/*.java`
- **全局 ObjectMapper 配置**: `backend/src/main/java/com/xiuxian/game/common/web/JacksonConfig.java`
- **Flyway 迁移**: `backend/src/main/resources/db/migration/`

---

*最后更新：2026-06-08*
