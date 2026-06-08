# JSON 字段去除与关系表重构方案

> 目标：将 60 个 JSON 列改造为规范的关系表设计，使用外键关联
> 原则：遵循数据库范式，提高可查询性、可维护性、数据完整性

---

## 一、重构优先级分级

### 🔴 高优先级（应立即重构）

**判断标准**：
- 需要按 JSON 内容查询、排序、统计
- 涉及业务逻辑判断（如掉落概率、成功率）
- 数据结构相对固定
- 频繁读写

### 🟡 中优先级（逐步重构）

**判断标准**：
- 结构相对稳定，但变化不频繁
- 主要用于配置，读多写少
- 可以先保留 JSON，待配置管理后台完善后再迁移

### 🟢 低优先级（可保留 JSON）

**判断标准**：
- 纯粹的快照/日志数据（不可变）
- 结构高度灵活，经常演进
- 不需要按内容查询

---

## 二、重构方案详解

### 🔴 高优先级重构

#### 2.1 掉落表系统（drop_table_json）

**当前问题**：
- `secret_realm_template.drop_table_json`
- `npc_template.drop_table_json`

存储示例：
```json
[
  {"itemTemplateId": "item_001", "chance": 0.1, "minQuantity": 1, "maxQuantity": 3},
  {"itemTemplateId": "item_002", "chance": 0.05, "minQuantity": 1, "maxQuantity": 1}
]
```

**问题**：
- 无法查询"哪些秘境/NPC 掉落某物品"
- 无法统计掉落概率分布
- 掉落权重计算依赖应用层

**重构方案**：创建关联表

```sql
-- 秘境掉落表
CREATE TABLE secret_realm_drop (
    id BIGINT PRIMARY KEY,
    realm_id BIGINT NOT NULL COMMENT '秘境模板ID',
    item_template_id BIGINT NOT NULL COMMENT '物品模板ID',
    drop_chance DECIMAL(5,4) NOT NULL COMMENT '掉落概率 0-1',
    min_quantity INT NOT NULL DEFAULT 1 COMMENT '最小数量',
    max_quantity INT NOT NULL DEFAULT 1 COMMENT '最大数量',
    weight INT NOT NULL DEFAULT 100 COMMENT '权重（用于多掉落池）',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (realm_id) REFERENCES secret_realm_template(id),
    FOREIGN KEY (item_template_id) REFERENCES item_template(id),
    INDEX idx_realm (realm_id),
    INDEX idx_item (item_template_id)
) COMMENT '秘境掉落表';

-- NPC掉落表
CREATE TABLE npc_drop (
    id BIGINT PRIMARY KEY,
    npc_template_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    drop_chance DECIMAL(5,4) NOT NULL,
    min_quantity INT NOT NULL DEFAULT 1,
    max_quantity INT NOT NULL DEFAULT 1,
    weight INT NOT NULL DEFAULT 100,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (npc_template_id) REFERENCES npc_template(id),
    FOREIGN KEY (item_template_id) REFERENCES item_template(id),
    INDEX idx_npc (npc_template_id),
    INDEX idx_item (item_template_id)
) COMMENT 'NPC掉落表';
```

**优势**：
- ✅ 可查询"所有掉落XX物品的秘境/NPC"
- ✅ 可统计掉落概率、调整平衡性
- ✅ 数据完整性由外键保证
- ✅ 支持批量修改掉落率

---

#### 2.2 物品效果系统（effect_json）

**当前问题**：
- `item_template.effect_json`

存储示例：
```json
[
  {"type": "HEAL", "value": 500, "targetStat": "hp"},
  {"type": "BUFF", "value": 20, "durationSec": 3600, "targetStat": "attack"}
]
```

**问题**：
- 无法查询"所有恢复HP的丹药"
- 无法统计BUFF类物品的数量分布
- 效果类型枚举在JSON字符串里，无法强制约束

**重构方案**：

```sql
CREATE TABLE item_effect (
    id BIGINT PRIMARY KEY,
    item_template_id BIGINT NOT NULL COMMENT '物品模板ID',
    effect_type VARCHAR(32) NOT NULL COMMENT '效果类型：HEAL/BUFF/DEBUFF/TOXIN_CURE/EXP_BOOST',
    effect_value INT NOT NULL COMMENT '效果数值',
    target_stat VARCHAR(32) COMMENT '目标属性：hp/mp/attack/defense',
    duration_seconds INT COMMENT '持续时间（秒），NULL表示即时',
    priority INT NOT NULL DEFAULT 0 COMMENT '执行优先级',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (item_template_id) REFERENCES item_template(id),
    INDEX idx_item (item_template_id),
    INDEX idx_type (effect_type),
    INDEX idx_stat (target_stat)
) COMMENT '物品效果表';
```

**优势**：
- ✅ 可查询"所有恢复HP > 500的丹药"
- ✅ 可统计各类型物品的分布
- ✅ effect_type 可改为 ENUM 强类型
- ✅ 支持效果组合查询

---

#### 2.3 装备词缀系统（affix_json）

**当前问题**：
- `player_equipment.affix_json`

存储示例：
```json
{
  "attack": 50,
  "defense": 30,
  "hp": 200,
  "critical": 5
}
```

**问题**：
- 无法查询"攻击力 > 40 的装备"
- 无法统计词缀分布做平衡性分析
- 属性名称不规范（字符串自由输入）

**重构方案**：

```sql
CREATE TABLE player_equipment_affix (
    id BIGINT PRIMARY KEY,
    equipment_id BIGINT NOT NULL COMMENT '装备ID',
    stat_type VARCHAR(32) NOT NULL COMMENT '属性类型：attack/defense/hp/mp/critical/dodge',
    stat_value INT NOT NULL COMMENT '属性值',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (equipment_id) REFERENCES player_equipment(id) ON DELETE CASCADE,
    INDEX idx_equipment (equipment_id),
    INDEX idx_stat_type (stat_type),
    UNIQUE KEY uk_equipment_stat (equipment_id, stat_type)
) COMMENT '装备词缀表';
```

**优势**：
- ✅ 可查询"攻击力最高的10件装备"
- ✅ 可统计词缀分布（哪些属性最常见）
- ✅ UNIQUE KEY 防止同一属性重复
- ✅ ON DELETE CASCADE 自动清理

---

#### 2.4 NPC 技能列表（skills_json）

**当前问题**：
- `npc_template.skills_json`

存储示例：
```json
["skill_001", "skill_002", "skill_003"]
```

**问题**：
- 无法查询"会使用XX技能的所有NPC"
- 无法统计技能使用频率
- 技能ID存为字符串，无外键约束

**重构方案**：

```sql
CREATE TABLE npc_skill (
    id BIGINT PRIMARY KEY,
    npc_template_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL COMMENT '技能ID',
    priority INT NOT NULL DEFAULT 0 COMMENT '使用优先级',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (npc_template_id) REFERENCES npc_template(id),
    FOREIGN KEY (skill_id) REFERENCES skill(id),
    INDEX idx_npc (npc_template_id),
    INDEX idx_skill (skill_id),
    UNIQUE KEY uk_npc_skill (npc_template_id, skill_id)
) COMMENT 'NPC技能表';
```

**优势**：
- ✅ 可查询"所有使用【雷击术】的NPC"
- ✅ 外键保证技能存在性
- ✅ 支持技能优先级排序

---

#### 2.5 配方系统（input_json / output_json）

**当前问题**：
- `recipe_template.input_json`
- `recipe_template.output_json`

存储示例：
```json
{
  "input": [{"itemTemplateId": "herb_001", "quantity": 3}, {"itemTemplateId": "herb_002", "quantity": 1}],
  "output": [{"itemTemplateId": "pill_001", "quantity": 1}]
}
```

**问题**：
- 无法查询"所有需要【灵草】的配方"
- 无法统计材料消耗量
- 无法反向查询"【灵草】可用于哪些配方"

**重构方案**：

```sql
CREATE TABLE recipe_input (
    id BIGINT PRIMARY KEY,
    recipe_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (recipe_id) REFERENCES recipe_template(id),
    FOREIGN KEY (item_template_id) REFERENCES item_template(id),
    INDEX idx_recipe (recipe_id),
    INDEX idx_item (item_template_id)
) COMMENT '配方输入材料';

CREATE TABLE recipe_output (
    id BIGINT PRIMARY KEY,
    recipe_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    min_quantity INT NOT NULL DEFAULT 1,
    max_quantity INT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (recipe_id) REFERENCES recipe_template(id),
    FOREIGN KEY (item_template_id) REFERENCES item_template(id),
    INDEX idx_recipe (recipe_id),
    INDEX idx_item (item_template_id)
) COMMENT '配方输出物品';
```

**优势**：
- ✅ 可查询"所有需要【灵草】的配方"
- ✅ 可统计材料总消耗量
- ✅ 支持范围产出（min/max quantity）

---

### 🟡 中优先级重构

#### 2.6 探幽事件选项（choices_json）

**当前问题**：
- `delve_event_template.choices_json`
- `player_node_delve.pending_event_choices_json`

**重构方案**：

```sql
CREATE TABLE delve_event_choice (
    id BIGINT PRIMARY KEY,
    event_template_id BIGINT NOT NULL,
    choice_id VARCHAR(64) NOT NULL COMMENT '选项唯一标识',
    choice_text TEXT NOT NULL COMMENT '选项文本',
    risk_level INT NOT NULL DEFAULT 0 COMMENT '风险等级 0-100',
    required_realm VARCHAR(32) COMMENT '需求境界',
    reward_exp INT DEFAULT 0,
    reward_spirit_stone INT DEFAULT 0,
    success_rate DECIMAL(5,2) COMMENT '成功率',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (event_template_id) REFERENCES delve_event_template(id),
    INDEX idx_event (event_template_id),
    UNIQUE KEY uk_event_choice (event_template_id, choice_id)
) COMMENT '探幽事件选项';
```

---

#### 2.7 任务条件与奖励（condition_json / reward_json）

**当前问题**：
- `daily_task_template.condition_json / reward_json`
- `achievement_template.condition_json / reward_json`
- `long_task_template.cost_json / reward_json`

**重构方案**：

```sql
CREATE TABLE task_condition (
    id BIGINT PRIMARY KEY,
    task_type VARCHAR(32) NOT NULL COMMENT 'DAILY/ACHIEVEMENT/LONG',
    task_id BIGINT NOT NULL COMMENT '任务ID',
    condition_type VARCHAR(32) NOT NULL COMMENT 'KILL_NPC/GATHER_ITEM/REACH_REALM',
    target_id VARCHAR(64) COMMENT '目标ID（如npc_id, item_id）',
    required_count INT NOT NULL DEFAULT 1,
    enabled TINYINT NOT NULL DEFAULT 1,
    INDEX idx_task (task_type, task_id),
    INDEX idx_type (condition_type)
) COMMENT '任务条件';

CREATE TABLE task_reward (
    id BIGINT PRIMARY KEY,
    task_type VARCHAR(32) NOT NULL,
    task_id BIGINT NOT NULL,
    reward_type VARCHAR(32) NOT NULL COMMENT 'EXP/SPIRIT_STONE/ITEM',
    reward_value BIGINT NOT NULL COMMENT '奖励数值或物品ID',
    quantity INT NOT NULL DEFAULT 1,
    enabled TINYINT NOT NULL DEFAULT 1,
    INDEX idx_task (task_type, task_id),
    INDEX idx_type (reward_type)
) COMMENT '任务奖励';
```

---

### 🟢 低优先级（可保留 JSON）

以下字段建议保留 JSON 格式：

#### 2.8 历史快照类

- `battle_record.battle_log_json` - 战斗日志快照
- `reward_record.reward_json` - 奖励发放快照
- `player_item_use_log.effect_result_json` - 使用结果快照
- `player_action_log.detail_json` - 行为详情快照

**理由**：
- 不可变历史记录
- 不需要按内容查询
- 主要用于日志审计和回溯

#### 2.9 玩家运行时状态

- `player_node_delve.state_json` - 探幽临时状态
- `player_event_chain.state_json` - 事件链进度
- `battle_room_state.room_json` - 战斗房间状态（建议移入 Redis）

**理由**：
- 高频变化的临时数据
- 结构可能随版本演进
- 保留 JSON 灵活性更高

---

## 三、迁移步骤

### 阶段一：创建新表结构（无数据迁移）

1. 编写 Flyway 迁移 `V50__create_relation_tables.sql`
2. 创建所有新的关联表
3. 暂不删除旧的 JSON 列

### 阶段二：双写阶段

1. 修改 Service 层，同时写入 JSON 和关系表
2. 新数据进入关系表
3. 读取逻辑优先从关系表读，JSON 作为降级

### 阶段三：数据迁移

1. 编写数据迁移脚本，解析 JSON 写入关系表
2. 分批迁移历史数据
3. 验证数据一致性

### 阶段四：切换读取

1. 修改 Service 层，完全从关系表读取
2. JSON 列停止写入，仅保留作为备份

### 阶段五：清理

1. 观察运行一段时间（如 1 个月）
2. 确认无问题后，删除 JSON 列
3. 更新文档和代码注释

---

## 四、代码改造示例

### 改造前（JSON 方式）

```java
// Service 层
public List<DropSpec> getSecretRealmDrops(Long realmId) {
    SecretRealmTemplate realm = realmMapper.selectById(realmId);
    String dropTableJson = realm.getDropTableJson();
    return dropTableParser.parse(dropTableJson);
}
```

### 改造后（关系表方式）

```java
// 新增 SecretRealmDropMapper
@Mapper
public interface SecretRealmDropMapper extends BaseMapper<SecretRealmDrop> {
}

// Service 层
public List<SecretRealmDrop> getSecretRealmDrops(Long realmId) {
    return secretRealmDropMapper.selectList(
        new LambdaQueryWrapper<SecretRealmDrop>()
            .eq(SecretRealmDrop::getRealmId, realmId)
            .eq(SecretRealmDrop::getEnabled, 1)
            .orderByDesc(SecretRealmDrop::getDropChance)
    );
}

// 可查询：哪些秘境掉落XX物品
public List<SecretRealmTemplate> getRealmsDropping(Long itemTemplateId) {
    List<SecretRealmDrop> drops = secretRealmDropMapper.selectList(
        new LambdaQueryWrapper<SecretRealmDrop>()
            .eq(SecretRealmDrop::getItemTemplateId, itemTemplateId)
            .eq(SecretRealmDrop::getEnabled, 1)
    );
    List<Long> realmIds = drops.stream().map(SecretRealmDrop::getRealmId).toList();
    return realmTemplateMapper.selectBatchIds(realmIds);
}
```

---

## 五、优势对比

| 维度 | JSON 方式 | 关系表方式 |
|------|----------|-----------|
| **查询能力** | ❌ 无法按内容查询 | ✅ 支持任意维度查询 |
| **数据完整性** | ❌ 无外键约束 | ✅ 外键保证引用完整性 |
| **统计分析** | ❌ 需应用层聚合 | ✅ SQL 直接聚合 |
| **索引优化** | ❌ 无法对 JSON 内容建索引 | ✅ 可对任意字段建索引 |
| **类型安全** | ❌ 字符串类型，易出错 | ✅ 强类型，编译期检查 |
| **并发控制** | ❌ 整体锁定 | ✅ 行级锁定 |
| **灵活性** | ✅ 结构易变更 | ❌ 变更需 ALTER TABLE |
| **存储空间** | ✅ 紧凑 | ❌ 需额外关联表 |

---

## 六、估算工作量

| 阶段 | 高优先级（6项） | 中优先级（2项） | 低优先级（保留） |
|------|---------------|---------------|----------------|
| 建表 | 2 天 | 1 天 | - |
| 代码改造 | 5 天 | 3 天 | - |
| 数据迁移脚本 | 3 天 | 2 天 | - |
| 测试验证 | 3 天 | 2 天 | - |
| **总计** | **13 天** | **8 天** | **0 天** |

**总工作量**：约 21 个工作日（1 个月）

---

## 七、风险与缓解

### 风险

1. **数据迁移失败**：JSON 格式不一致导致解析失败
2. **性能下降**：关联表查询可能比 JSON 解析慢（初期）
3. **兼容性**：旧代码依赖 JSON 格式

### 缓解措施

1. **双写阶段**：保留 JSON 列作为备份，可随时回滚
2. **分批迁移**：先迁移配置数据（模板表），再迁移玩家数据
3. **性能监控**：重点监控高频查询的响应时间
4. **灰度发布**：先在测试环境验证，再逐步上线

---

*制定时间：2026-06-08*  
*下一步：选择 1-2 个高优先级项目试点重构*
