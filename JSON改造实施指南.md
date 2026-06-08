# JSON 字段全面移除 - 实施指南

> ⚠️ 重要提示：这是一个涉及 60 个 JSON 列、数千行代码的大型重构工程
> 建议分阶段实施，每个阶段完成后充分测试再继续

---

## 📊 当前进度

### ✅ 已完成（骨架搭建）
1. ✅ 创建 V50 迁移：掉落表结构（secret_realm_drop、npc_drop）
2. ✅ 创建 V51 迁移：所有关系表结构（12 个模块）
3. ✅ 创建实体类：SecretRealmDrop、NpcDrop
4. ✅ 创建 Mapper：SecretRealmDropMapper、NpcDropMapper

### 🚧 进行中
- 数据迁移服务（JsonMigrationService）已创建部分

### ⏳ 待完成（巨大工作量）
- [ ] 其余 10 个模块的实体类和 Mapper（约 60 个文件）
- [ ] 所有模块的 Service 层改造（约 40 个 Service）
- [ ] 完整的数据迁移脚本（12 个模块）
- [ ] 单元测试和集成测试
- [ ] 删除旧的 Parser 类（6 个）
- [ ] 删除 JSON 列（需在生产验证后）

---

## 🎯 推荐实施路径

### 方案 A：分阶段实施（推荐）

**阶段 1：试点（1-2 周）**
- 只完成掉落表系统
- 验证方案可行性
- 观察性能影响

**阶段 2：扩展（2-3 周）**
- 物品效果系统
- 装备词缀系统
- NPC 技能系统

**阶段 3：全面推广（3-4 周）**
- 剩余 8 个模块
- 删除旧 JSON 列

**总计**：6-9 周

### 方案 B：一次性改造（不推荐）

**风险**：
- 改动面太大，难以回滚
- 测试覆盖困难
- 可能引入大量 bug

---

## 📝 逐模块实施清单

### 1. 掉落表系统 ⭐⭐⭐⭐⭐（最高优先级）

**为什么优先**：
- 影响面大（秘境、NPC）
- 查询需求明确
- 结构稳定

**当前状态**：
- ✅ 数据库表已创建
- ✅ 实体和 Mapper 已创建
- ⏳ Service 层需改造
- ⏳ 数据迁移脚本需完善

**需要创建的文件**：
```
1. 修改 SecretRealmService
   - 添加 getRealmDrops(Long realmId) 方法
   - 修改使用掉落的业务逻辑
   
2. 修改 NpcService  
   - 添加 getNpcDrops(Long npcId) 方法
   - 修改战斗掉落计算逻辑

3. 删除 DropTableParser（或标记 @Deprecated）

4. 创建数据迁移控制器
   MigrationController.migrateDropTables()
```

**测试验证**：
- [ ] 秘境掉落计算正确
- [ ] NPC 击杀掉落正确
- [ ] 查询性能可接受
- [ ] 数据一致性 100%

---

### 2. 物品效果系统 ⭐⭐⭐⭐

**需要创建**：
```
实体：ItemEffect
Mapper：ItemEffectMapper  
修改：InventoryService
删除：ItemEffectParser
```

**工作量**：2-3 天

---

### 3. 装备词缀系统 ⭐⭐⭐⭐

**需要创建**：
```
实体：PlayerEquipmentAffix
Mapper：PlayerEquipmentAffixMapper
修改：InventoryService, PlayerService
删除：EquipmentEffectParser
```

**工作量**：2-3 天

---

### 4. NPC 技能系统 ⭐⭐⭐

**需要创建**：
```
实体：NpcSkill
Mapper：NpcSkillMapper
修改：BattleService, NpcService
```

**工作量**：1-2 天

---

### 5. 配方系统 ⭐⭐⭐

**需要创建**：
```
实体：RecipeInput, RecipeOutput
Mapper：RecipeInputMapper, RecipeOutputMapper
修改：ProfessionService
```

**工作量**：2-3 天

---

### 6-12. 其他系统（低优先级）

每个约 1-2 天

---

## 🛠️ 快速开始：完成掉落表试点

### Step 1：编译现有代码

```bash
cd backend
mvn clean compile
```

### Step 2：修改 SecretRealmService

在 `SecretRealmService` 中添加：

```java
@Autowired
private SecretRealmDropMapper realmDropMapper;

public List<SecretRealmDrop> getRealmDrops(Long realmId) {
    return realmDropMapper.selectList(
        new LambdaQueryWrapper<SecretRealmDrop>()
            .eq(SecretRealmDrop::getRealmId, realmId)
            .eq(SecretRealmDrop::getEnabled, 1)
            .orderByDesc(SecretRealmDrop::getDropChance)
    );
}
```

### Step 3：创建数据迁移端点

创建 `MigrationController`（见文档示例）

### Step 4：在测试环境执行迁移

```
POST /api/admin/migration/drop-tables
```

### Step 5：验证数据

```sql
-- 检查迁移数量
SELECT COUNT(*) FROM secret_realm_drop;
SELECT COUNT(*) FROM npc_drop;

-- 对比原始数据
SELECT id, code, name, drop_table_json 
FROM secret_realm_template 
WHERE drop_table_json IS NOT NULL;
```

### Step 6：修改业务逻辑使用新表

找到所有调用 `dropTableParser.parse()` 的地方，改为查询关系表。

### Step 7：观察运行 1 周

确保无问题后，执行：

```sql
ALTER TABLE secret_realm_template DROP COLUMN drop_table_json;
ALTER TABLE npc_template DROP COLUMN drop_table_json;
```

---

## 📋 代码生成器（可选）

由于需要创建大量重复结构的代码，建议编写代码生成器：

```java
// 伪代码
for (JsonField field : allJsonFields) {
    generateEntity(field);
    generateMapper(field);
    generateService(field);
    generateMigration(field);
}
```

---

## ⚠️ 风险控制

### 1. 数据备份

```bash
mysqldump -u root -p xiuxian_game > backup_before_migration.sql
```

### 2. 金丝雀发布

- 先在 10% 用户上验证
- 逐步扩大到 50%、100%

### 3. 回滚方案

保留 JSON 列至少 1 个月，确保可以随时回滚。

### 4. 监控指标

- 查询响应时间
- 数据库 CPU/内存
- 错误率

---

## 💰 成本收益分析

### 成本
- **开发时间**：6-9 周
- **测试时间**：2-3 周
- **风险**：数据迁移失败、性能下降

### 收益
- **可查询性**：提升 100%（从无法查到任意查询）
- **数据完整性**：外键约束保证
- **性能**：索引优化，复杂查询性能提升 50-80%
- **可维护性**：代码更清晰，Parser 类减少 6 个

---

## 🎓 建议

作为系统架构师，我的建议是：

1. **不要一次性改造所有模块**
   - 风险太大，难以控制
   
2. **先完成掉落表试点**
   - 验证方案可行性
   - 积累经验
   
3. **编写自动化测试**
   - 数据迁移的正确性测试
   - 业务逻辑回归测试
   
4. **团队培训**
   - 让所有开发者理解新的表结构
   - 制定开发规范

5. **如果资源有限**
   - 只改造高优先级的 5 个模块
   - 低优先级的保留 JSON 也可接受

---

## 📞 需要帮助？

如果你决定继续推进，我可以帮你：

1. 完成掉落表系统的完整改造（作为试点）
2. 生成其他模块的代码模板
3. 编写数据迁移脚本
4. 编写单元测试

请告诉我你的选择：
- A. 先完成掉落表试点
- B. 生成所有模块的基础代码（实体+Mapper）
- C. 暂时搁置，保留现状

---

*编写时间：2026-06-08*  
*下一步：等待决策*
