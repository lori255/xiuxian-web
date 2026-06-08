# JSON 去除实施示例 - 掉落表系统重构

> 本文档展示如何将 `secret_realm_template.drop_table_json` 和 `npc_template.drop_table_json` 重构为关系表

---

## 一、现状分析

### 当前表结构

```sql
-- 秘境模板表
CREATE TABLE secret_realm_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) UNIQUE NOT NULL,
    name VARCHAR(64) NOT NULL,
    description TEXT,
    drop_table_json JSON,  -- 👈 需要拆分
    -- ... 其他字段
);

-- NPC模板表
CREATE TABLE npc_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) UNIQUE NOT NULL,
    name VARCHAR(64) NOT NULL,
    drop_table_json JSON,  -- 👈 需要拆分
    -- ... 其他字段
);
```

### 当前 JSON 数据示例

```json
// secret_realm_template.drop_table_json
[
  {
    "itemTemplateId": "pill_healing_001",
    "chance": 0.3,
    "minQuantity": 1,
    "maxQuantity": 3
  },
  {
    "itemTemplateId": "material_herb_001",
    "chance": 0.5,
    "minQuantity": 2,
    "maxQuantity": 5
  }
]
```

### 当前 Java 代码

```java
// DropTableParser.java
@Component
public class DropTableParser {
    public List<DropSpec> parse(String json) {
        // 解析 JSON 返回 DropSpec 列表
    }
}

// SecretRealmService.java
public List<DropSpec> getRealmDrops(Long realmId) {
    SecretRealmTemplate realm = realmMapper.selectById(realmId);
    return dropTableParser.parse(realm.getDropTableJson());
}
```

### 存在的问题

❌ 无法查询："哪些秘境掉落【回灵丹】？"  
❌ 无法统计："【回灵丹】的平均掉落率是多少？"  
❌ 无法批量调整："把所有秘境的丹药掉落率提升 10%"  
❌ 无外键约束：`itemTemplateId` 可能指向不存在的物品  
❌ 无索引支持：按掉落率排序需要全表扫描 + 应用层解析

---

## 二、重构方案

### 步骤 1：创建新的关联表

```sql
-- Flyway 迁移文件：V50__create_drop_tables.sql

-- 秘境掉落表
CREATE TABLE secret_realm_drop (
    id BIGINT PRIMARY KEY COMMENT '主键',
    realm_id BIGINT NOT NULL COMMENT '秘境模板ID',
    item_template_id BIGINT NOT NULL COMMENT '物品模板ID',
    drop_chance DECIMAL(5,4) NOT NULL COMMENT '掉落概率 0-1',
    min_quantity INT NOT NULL DEFAULT 1 COMMENT '最小数量',
    max_quantity INT NOT NULL DEFAULT 1 COMMENT '最大数量',
    weight INT NOT NULL DEFAULT 100 COMMENT '权重（用于多掉落池）',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- 外键约束
    CONSTRAINT fk_realm_drop_realm 
        FOREIGN KEY (realm_id) REFERENCES secret_realm_template(id) 
        ON DELETE CASCADE,
    CONSTRAINT fk_realm_drop_item 
        FOREIGN KEY (item_template_id) REFERENCES item_template(id) 
        ON DELETE CASCADE,
    
    -- 索引
    INDEX idx_realm (realm_id),
    INDEX idx_item (item_template_id),
    INDEX idx_chance (drop_chance DESC),
    
    -- 唯一约束：同一秘境不能有重复物品
    UNIQUE KEY uk_realm_item (realm_id, item_template_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 
COMMENT='秘境掉落表';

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
    
    CONSTRAINT fk_npc_drop_npc 
        FOREIGN KEY (npc_template_id) REFERENCES npc_template(id) 
        ON DELETE CASCADE,
    CONSTRAINT fk_npc_drop_item 
        FOREIGN KEY (item_template_id) REFERENCES item_template(id) 
        ON DELETE CASCADE,
    
    INDEX idx_npc (npc_template_id),
    INDEX idx_item (item_template_id),
    INDEX idx_chance (drop_chance DESC),
    UNIQUE KEY uk_npc_item (npc_template_id, item_template_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 
COMMENT='NPC掉落表';
```

### 步骤 2：创建实体类

```java
// SecretRealmDrop.java
package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("secret_realm_drop")
public class SecretRealmDrop {
    @TableId
    private Long id;
    private Long realmId;
    private Long itemTemplateId;
    private BigDecimal dropChance;
    private Integer minQuantity;
    private Integer maxQuantity;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

// NpcDrop.java
package com.xiuxian.game.npc.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("npc_drop")
public class NpcDrop {
    @TableId
    private Long id;
    private Long npcTemplateId;
    private Long itemTemplateId;
    private BigDecimal dropChance;
    private Integer minQuantity;
    private Integer maxQuantity;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

### 步骤 3：创建 Mapper

```java
// SecretRealmDropMapper.java
package com.xiuxian.game.exploration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.exploration.entity.SecretRealmDrop;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SecretRealmDropMapper extends BaseMapper<SecretRealmDrop> {
}

// NpcDropMapper.java
package com.xiuxian.game.npc.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.npc.entity.NpcDrop;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NpcDropMapper extends BaseMapper<NpcDrop> {
}
```

### 步骤 4：修改 Service 层（双写阶段）

```java
// SecretRealmService.java (部分代码)
@Service
public class SecretRealmService {
    
    private final SecretRealmDropMapper realmDropMapper;
    private final DropTableParser dropTableParser; // 暂时保留
    
    /**
     * 获取秘境掉落列表（新版本 - 从关系表读取）
     */
    public List<SecretRealmDrop> getRealmDrops(Long realmId) {
        return realmDropMapper.selectList(
            new LambdaQueryWrapper<SecretRealmDrop>()
                .eq(SecretRealmDrop::getRealmId, realmId)
                .eq(SecretRealmDrop::getEnabled, 1)
                .orderByDesc(SecretRealmDrop::getDropChance)
        );
    }
    
    /**
     * 获取秘境掉落列表（旧版本 - 兼容性保留）
     * @deprecated 使用 getRealmDrops(Long realmId) 代替
     */
    @Deprecated
    public List<DropSpec> getRealmDropsLegacy(Long realmId) {
        SecretRealmTemplate realm = realmMapper.selectById(realmId);
        return dropTableParser.parse(realm.getDropTableJson());
    }
    
    /**
     * 新增掉落配置（双写阶段）
     */
    @Transactional
    public void addDrop(Long realmId, Long itemTemplateId, 
                        BigDecimal chance, int minQty, int maxQty) {
        // 1. 写入关系表（新）
        SecretRealmDrop drop = new SecretRealmDrop();
        drop.setId(IdWorker.getId());
        drop.setRealmId(realmId);
        drop.setItemTemplateId(itemTemplateId);
        drop.setDropChance(chance);
        drop.setMinQuantity(minQty);
        drop.setMaxQuantity(maxQty);
        drop.setEnabled(1);
        realmDropMapper.insert(drop);
        
        // 2. 同步更新 JSON（双写，暂时保留）
        syncDropTableJson(realmId);
    }
    
    /**
     * 同步关系表到 JSON（双写阶段使用）
     */
    private void syncDropTableJson(Long realmId) {
        List<SecretRealmDrop> drops = getRealmDrops(realmId);
        List<DropSpec> specs = drops.stream()
            .map(d -> new DropSpec(
                d.getItemTemplateId().toString(),
                d.getDropChance().doubleValue(),
                d.getMinQuantity(),
                d.getMaxQuantity()
            ))
            .toList();
        
        String json = objectMapper.writeValueAsString(specs);
        realmMapper.updateDropTableJson(realmId, json);
    }
}
```

### 步骤 5：数据迁移脚本

```java
// DropTableMigrationService.java
@Service
public class DropTableMigrationService {
    
    private final SecretRealmTemplateMapper realmMapper;
    private final SecretRealmDropMapper realmDropMapper;
    private final NpcTemplateMapper npcMapper;
    private final NpcDropMapper npcDropMapper;
    private final DropTableParser dropTableParser;
    
    /**
     * 迁移所有秘境掉落表
     */
    @Transactional
    public void migrateSecretRealmDrops() {
        List<SecretRealmTemplate> realms = realmMapper.selectList(null);
        int migrated = 0;
        int failed = 0;
        
        for (SecretRealmTemplate realm : realms) {
            try {
                String json = realm.getDropTableJson();
                if (json == null || json.isBlank()) {
                    continue;
                }
                
                List<DropSpec> specs = dropTableParser.parse(json);
                for (DropSpec spec : specs) {
                    SecretRealmDrop drop = new SecretRealmDrop();
                    drop.setId(IdWorker.getId());
                    drop.setRealmId(realm.getId());
                    drop.setItemTemplateId(Long.parseLong(spec.itemTemplateId()));
                    drop.setDropChance(BigDecimal.valueOf(spec.chance()));
                    drop.setMinQuantity(spec.minQuantity());
                    drop.setMaxQuantity(spec.maxQuantity());
                    drop.setWeight(100);
                    drop.setEnabled(1);
                    
                    realmDropMapper.insert(drop);
                }
                
                migrated++;
                log.info("迁移秘境掉落表成功: {} ({})", realm.getName(), realm.getCode());
                
            } catch (Exception e) {
                failed++;
                log.error("迁移秘境掉落表失败: {} ({})", realm.getName(), realm.getCode(), e);
            }
        }
        
        log.info("秘境掉落表迁移完成: 成功={}, 失败={}", migrated, failed);
    }
    
    /**
     * 迁移所有 NPC 掉落表
     */
    @Transactional
    public void migrateNpcDrops() {
        // 类似实现...
    }
}

// 创建一个 Controller 端点用于执行迁移（仅管理员可访问）
@RestController
@RequestMapping("/api/admin/migration")
public class MigrationController {
    
    private final DropTableMigrationService migrationService;
    
    @PostMapping("/drop-tables")
    public ApiResponse<String> migrateDropTables(@CurrentPlayerId Long playerId) {
        // 验证管理员权限
        playerService.requireAdmin(playerId);
        
        migrationService.migrateSecretRealmDrops();
        migrationService.migrateNpcDrops();
        
        return ApiResponse.ok("掉落表迁移完成");
    }
}
```

### 步骤 6：新功能示例（关系表的优势）

```java
// 新增的查询功能
@Service
public class DropAnalysisService {
    
    /**
     * 查询所有掉落指定物品的秘境
     */
    public List<SecretRealmTemplate> findRealmsDropping(Long itemTemplateId) {
        List<SecretRealmDrop> drops = realmDropMapper.selectList(
            new LambdaQueryWrapper<SecretRealmDrop>()
                .eq(SecretRealmDrop::getItemTemplateId, itemTemplateId)
                .eq(SecretRealmDrop::getEnabled, 1)
        );
        
        Set<Long> realmIds = drops.stream()
            .map(SecretRealmDrop::getRealmId)
            .collect(Collectors.toSet());
        
        return realmTemplateMapper.selectBatchIds(realmIds);
    }
    
    /**
     * 统计物品掉落率分布
     */
    public Map<String, Object> getDropStats(Long itemTemplateId) {
        List<SecretRealmDrop> drops = realmDropMapper.selectList(
            new LambdaQueryWrapper<SecretRealmDrop>()
                .eq(SecretRealmDrop::getItemTemplateId, itemTemplateId)
                .eq(SecretRealmDrop::getEnabled, 1)
        );
        
        DoubleSummaryStatistics stats = drops.stream()
            .mapToDouble(d -> d.getDropChance().doubleValue())
            .summaryStatistics();
        
        return Map.of(
            "count", drops.size(),
            "avgChance", stats.getAverage(),
            "minChance", stats.getMin(),
            "maxChance", stats.getMax()
        );
    }
    
    /**
     * 批量调整掉落率
     */
    @Transactional
    public void adjustDropRate(Long itemTemplateId, double multiplier) {
        List<SecretRealmDrop> drops = realmDropMapper.selectList(
            new LambdaQueryWrapper<SecretRealmDrop>()
                .eq(SecretRealmDrop::getItemTemplateId, itemTemplateId)
                .eq(SecretRealmDrop::getEnabled, 1)
        );
        
        for (SecretRealmDrop drop : drops) {
            BigDecimal newChance = drop.getDropChance()
                .multiply(BigDecimal.valueOf(multiplier))
                .min(BigDecimal.ONE); // 上限 1.0
            
            drop.setDropChance(newChance);
            realmDropMapper.updateById(drop);
        }
        
        log.info("批量调整掉落率完成: 物品={}, 倍率={}, 影响数={}", 
                 itemTemplateId, multiplier, drops.size());
    }
}
```

---

## 三、迁移时间表

| 周数 | 任务 | 状态 |
|------|------|------|
| Week 1 | 创建新表结构 + 实体 + Mapper | ⬜ |
| Week 2 | Service 层双写改造 + 单元测试 | ⬜ |
| Week 3 | 数据迁移脚本开发 + 测试环境验证 | ⬜ |
| Week 4 | 生产环境灰度迁移 + 监控 | ⬜ |
| Week 5 | 切换读取逻辑到关系表 | ⬜ |
| Week 6 | 观察期（保留 JSON 列作为备份）| ⬜ |
| Week 7-8 | 清理 JSON 列 + 文档更新 | ⬜ |

---

## 四、验证清单

### 功能验证

- [ ] 秘境掉落计算正确
- [ ] NPC 击杀掉落正确
- [ ] 掉落概率符合预期
- [ ] 数量范围（min/max）正确

### 性能验证

- [ ] 查询响应时间 < 100ms
- [ ] 批量操作性能可接受
- [ ] 数据库 CPU/内存使用正常

### 数据一致性验证

- [ ] 新旧数据对比 100% 一致
- [ ] 外键约束生效
- [ ] 唯一约束生效

### 兼容性验证

- [ ] 旧代码降级路径可用
- [ ] 前端接口不受影响
- [ ] 回滚方案可行

---

## 五、回滚方案

如果迁移后发现问题，按以下步骤回滚：

1. **立即切换读取逻辑**：改回从 JSON 列读取
2. **停止写入关系表**：仅写入 JSON
3. **数据修复**：如果关系表有新数据，同步回 JSON
4. **问题排查**：找出根因后再次尝试

保险措施：
- JSON 列在观察期（6周）内不删除
- 关系表可随时重建（有完整迁移脚本）
- 双写阶段保证两边数据一致

---

*示例编写时间：2026-06-08*  
*下一步：在测试环境执行 Week 1 任务*
