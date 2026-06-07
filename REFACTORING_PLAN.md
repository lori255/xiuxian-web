# 修仙Web项目 - 重构计划

## 概述
基于代码审查发现的问题，本文档提供详细的重构计划和实施步骤。

---

## 阶段一：关键问题修复（1-2周，P0优先级）

### 1. 添加乐观锁机制 🔥

**目标**: 防止并发修改导致的数据不一致

**步骤**:

#### 1.1 数据库迁移
```sql
-- V36__add_version_fields.sql
ALTER TABLE player ADD COLUMN version INT NOT NULL DEFAULT 0;
ALTER TABLE player_item ADD COLUMN version INT NOT NULL DEFAULT 0;
ALTER TABLE market_listing ADD COLUMN version INT NOT NULL DEFAULT 0;
ALTER TABLE market_buy_order ADD COLUMN version INT NOT NULL DEFAULT 0;
```

#### 1.2 实体类修改
```java
// Player.java
@Data
@TableName("player")
public class Player {
    @TableId
    private Long id;
    
    @Version  // MyBatis-Plus 乐观锁
    private Integer version;
    
    // ... 其他字段
}
```

#### 1.3 配置 MyBatis-Plus 拦截器
```java
@Configuration
public class MybatisPlusConfig {
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return interceptor;
    }
}
```

#### 1.4 Service 层适配
```java
// 修改前
public void updatePlayer(Player player) {
    playerMapper.updateById(player);
}

// 修改后
public void updatePlayer(Player player) {
    int updated = playerMapper.updateById(player);
    if (updated == 0) {
        throw new BusinessException("数据已被修改，请刷新后重试");
    }
}
```

**影响范围**: 
- `PlayerService`
- `InventoryService`
- `MarketService`
- 所有涉及资源修改的 Service

**验证**: 编写并发测试用例

---

### 2. 完善 GameConfigService 缓存机制

**目标**: 避免缓存穿透和重复查询

**实施**:
```java
@Service
public class GameConfigService {
    private static final long CACHE_MILLIS = 60_000L;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private Map<String, String> cachedValues = Map.of();
    private long cachedAtMillis = 0L;
    
    private Map<String, String> snapshot() {
        long now = System.currentTimeMillis();
        
        // 读锁检查
        lock.readLock().lock();
        try {
            if (cachedAtMillis != 0L && now - cachedAtMillis < CACHE_MILLIS) {
                return cachedValues;
            }
        } finally {
            lock.readLock().unlock();
        }
        
        // 写锁更新
        lock.writeLock().lock();
        try {
            // Double-check
            if (cachedAtMillis != 0L && now - cachedAtMillis < CACHE_MILLIS) {
                return cachedValues;
            }
            
            List<GameConfig> configs = gameConfigMapper.selectList(
                new LambdaQueryWrapper<GameConfig>().eq(GameConfig::getEnabled, 1)
            );
            
            Map<String, String> map = new HashMap<>();
            for (GameConfig config : configs) {
                if (config.getConfigValue() != null) {
                    map.put(config.getConfigKey(), config.getConfigValue());
                }
            }
            
            cachedValues = Map.copyOf(map); // 不可变集合
            cachedAtMillis = now;
            return cachedValues;
        } finally {
            lock.writeLock().unlock();
        }
    }
}
```

---

### 3. 细化异常处理

**目标**: 提供更好的错误信息和调试支持

**实施**:
```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    
    @Value("${spring.profiles.active:prod}")
    private String activeProfile;
    
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleBusinessException(BusinessException exception) {
        return ApiResponse.fail(exception.getMessage(), exception.getCode());
    }
    
    @ExceptionHandler(OptimisticLockException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiResponse<Void> handleOptimisticLock(OptimisticLockException exception) {
        log.warn("Optimistic lock conflict: {}", exception.getMessage());
        return ApiResponse.fail("数据已被修改，请刷新后重试", "CONFLICT");
    }
    
    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiResponse<Void> handleDataAccessException(DataAccessException exception) {
        log.error("Database error", exception);
        return ApiResponse.fail("数据库访问异常，请稍后重试", "DATABASE_ERROR");
    }
    
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleException(Exception exception) {
        log.error("Unhandled server exception", exception);
        
        String message = "dev".equals(activeProfile) 
            ? exception.getMessage() 
            : "服务器内部错误，请稍后再试";
            
        // 发送告警（接入告警系统）
        alertService.sendAlert("INTERNAL_ERROR", exception);
        
        return ApiResponse.fail(message, "INTERNAL_ERROR");
    }
}
```

---

## 阶段二：代码质量提升（2-4周，P1优先级）

### 4. 重构前端 API 层

**目标**: 按模块拆分，提升可维护性

**文件结构**:
```
frontend/src/api/
├── index.ts          // 导出所有 API
├── types/            // 类型定义
│   ├── player.ts
│   ├── battle.ts
│   ├── market.ts
│   └── ...
├── modules/
│   ├── player.ts     // 玩家相关 API
│   ├── battle.ts     // 战斗相关 API
│   ├── market.ts     // 市场相关 API
│   └── ...
└── http.ts           // 基础 HTTP 工具
```

**示例**:
```typescript
// api/types/player.ts
export interface PlayerProfile {
  id: number
  nickname: string
  realm: string
  // ...
}

// api/modules/player.ts
import { request } from '../http'
import type { PlayerProfile } from '../types/player'

export const playerApi = {
  me: () => request<PlayerProfile>('/api/player/me'),
  inspectPlayer: (playerId: number) => 
    request<PlayerInspect>(`/api/player/${playerId}/inspect`),
}

// api/index.ts
export * from './modules/player'
export * from './modules/battle'
// ...
```

---

### 5. 提取硬编码配置

**目标**: 所有配置外部化

#### 5.1 创建常量文件
```typescript
// frontend/src/constants/storage.ts
export const STORAGE_KEYS = {
  AUTH_TOKEN: 'xiuxian-token',
  USER_SETTINGS: 'xiuxian-user-settings',
} as const

// frontend/src/constants/errors.ts
export const AUTH_EXPIRED_MESSAGES = new Set([
  '缺少登录令牌',
  '登录已失效',
])

export const AUTH_EXPIRED_CODES = new Set([
  'AUTH_MISSING',
  'AUTH_EXPIRED',
])
```

#### 5.2 修改使用处
```typescript
// 修改前
const tokenKey = 'xiuxian-token'

// 修改后
import { STORAGE_KEYS } from '@/constants/storage'
const tokenKey = STORAGE_KEYS.AUTH_TOKEN
```

---

### 6. 添加单元测试

**目标**: 核心业务逻辑测试覆盖率 ≥70%

**测试框架**: JUnit 5 + Mockito + MockMvc

**示例**:
```java
@SpringBootTest
class MarketServiceTest {
    
    @Autowired
    private MarketService marketService;
    
    @MockBean
    private PlayerItemMapper playerItemMapper;
    
    @Test
    @DisplayName("创建挂单 - 成功")
    void createListing_success() {
        // Given
        Long playerId = 1L;
        PlayerItem item = new PlayerItem();
        item.setId(100L);
        item.setQuantity(10);
        
        when(playerItemMapper.selectOne(any())).thenReturn(item);
        when(playerItemMapper.decrementQuantity(any(), any(), anyInt())).thenReturn(1);
        
        // When
        CreateMarketListingRequest request = new CreateMarketListingRequest(1L, 5, 100L);
        MarketActionResponse response = marketService.createListing(playerId, request);
        
        // Then
        assertNotNull(response);
        assertEquals(5, response.listing().quantity());
    }
    
    @Test
    @DisplayName("创建挂单 - 数量不足")
    void createListing_insufficientQuantity() {
        // Given
        Long playerId = 1L;
        PlayerItem item = new PlayerItem();
        item.setQuantity(3);
        
        when(playerItemMapper.selectOne(any())).thenReturn(item);
        
        // When & Then
        CreateMarketListingRequest request = new CreateMarketListingRequest(1L, 5, 100L);
        assertThrows(BusinessException.class, () -> {
            marketService.createListing(playerId, request);
        });
    }
    
    @Test
    @DisplayName("并发创建挂单 - 乐观锁冲突")
    void createListing_concurrentModification() throws Exception {
        // 模拟并发场景
        // ...
    }
}
```

---

### 7. 统一日志规范

**目标**: 所有关键操作记录日志，支持链路追踪

#### 7.1 添加 MDC 链路追踪
```java
@Component
public class TraceIdFilter extends OncePerRequestFilter {
    
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        
        String traceId = UUID.randomUUID().toString();
        MDC.put("traceId", traceId);
        response.addHeader("X-Trace-Id", traceId);
        
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.clear();
        }
    }
}
```

#### 7.2 日志格式规范
```yaml
# application.yml
logging:
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] [%X{traceId}] %-5level %logger{36} - %msg%n"
  level:
    com.xiuxian.game: info
    com.xiuxian.game.market: debug  # 关键模块开启 debug
```

#### 7.3 关键操作日志
```java
@Service
public class MarketService {
    
    private static final Logger log = LoggerFactory.getLogger(MarketService.class);
    
    @Transactional
    public MarketActionResponse createListing(Long playerId, CreateMarketListingRequest request) {
        log.info("Player {} creating market listing: itemTemplateId={}, quantity={}, unitPrice={}",
                playerId, request.itemTemplateId(), request.quantity(), request.unitPrice());
        
        try {
            // 业务逻辑
            MarketActionResponse response = ...;
            
            log.info("Player {} created market listing: listingId={}", 
                    playerId, response.listing().id());
            return response;
        } catch (BusinessException e) {
            log.warn("Player {} failed to create listing: {}", playerId, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Player {} encountered error creating listing", playerId, e);
            throw e;
        }
    }
}
```

---

## 阶段三：性能优化（1-2月，P2优先级）

### 8. 数据库查询优化

#### 8.1 添加缺失的索引
```sql
-- V37__add_performance_indexes.sql

-- 市场查询优化
CREATE INDEX idx_market_listing_composite 
ON market_listing(status, unit_price, listed_at);

-- 背包查询优化
CREATE INDEX idx_player_item_template 
ON player_item(player_id, item_template_id, quantity);

-- 战斗记录查询优化
CREATE INDEX idx_battle_record_player_time 
ON battle_record(attacker_id, created_at);
```

#### 8.2 N+1 查询优化
```java
// 修改前 - N+1 查询
public List<MarketListingResponse> listings() {
    List<MarketListing> listings = listingMapper.selectList(...);
    return listings.stream()
        .map(listing -> {
            ItemTemplate template = itemTemplateMapper.selectById(listing.getItemTemplateId()); // N次查询
            Player seller = playerMapper.selectById(listing.getSellerPlayerId()); // N次查询
            return toResponse(listing, template, seller);
        })
        .toList();
}

// 修改后 - 批量查询
public List<MarketListingResponse> listings() {
    List<MarketListing> listings = listingMapper.selectList(...);
    
    Set<Long> itemTemplateIds = listings.stream()
        .map(MarketListing::getItemTemplateId)
        .collect(Collectors.toSet());
    Map<Long, ItemTemplate> templates = itemTemplateMapper
        .selectBatchIds(itemTemplateIds).stream()
        .collect(Collectors.toMap(ItemTemplate::getId, Function.identity()));
    
    Set<Long> sellerIds = listings.stream()
        .map(MarketListing::getSellerPlayerId)
        .collect(Collectors.toSet());
    Map<Long, Player> sellers = playerMapper
        .selectBatchIds(sellerIds).stream()
        .collect(Collectors.toMap(Player::getId, Function.identity()));
    
    return listings.stream()
        .map(listing -> toResponse(listing, templates.get(listing.getItemTemplateId()), 
                                    sellers.get(listing.getSellerPlayerId())))
        .toList();
}
```

---

### 9. Redis 缓存优化

#### 9.1 热点数据缓存
```java
@Service
public class ItemTemplateCacheService {
    
    @Autowired
    private StringRedisTemplate redisTemplate;
    
    @Autowired
    private ItemTemplateMapper itemTemplateMapper;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    private static final String CACHE_KEY_PREFIX = "item:template:";
    private static final Duration CACHE_TTL = Duration.ofHours(1);
    
    public ItemTemplate getById(Long id) {
        String cacheKey = CACHE_KEY_PREFIX + id;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        
        if (cached != null) {
            return objectMapper.readValue(cached, ItemTemplate.class);
        }
        
        ItemTemplate template = itemTemplateMapper.selectById(id);
        if (template != null) {
            redisTemplate.opsForValue().set(
                cacheKey,
                objectMapper.writeValueAsString(template),
                CACHE_TTL
            );
        }
        
        return template;
    }
    
    public void evict(Long id) {
        redisTemplate.delete(CACHE_KEY_PREFIX + id);
    }
}
```

#### 9.2 使用 Spring Cache 注解
```java
@Configuration
@EnableCaching
public class CacheConfig {
    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofHours(1))
            .serializeValuesWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new GenericJackson2JsonRedisSerializer()));
        
        return RedisCacheManager.builder(factory)
            .cacheDefaults(config)
            .build();
    }
}

@Service
public class ItemTemplateService {
    @Cacheable(value = "itemTemplates", key = "#id")
    public ItemTemplate getById(Long id) {
        return itemTemplateMapper.selectById(id);
    }
    
    @CacheEvict(value = "itemTemplates", key = "#id")
    public void update(Long id, ItemTemplate template) {
        itemTemplateMapper.updateById(template);
    }
}
```

---

### 10. 数据库连接池监控

**目标**: 监控数据库性能，及时发现问题

**实施**:
```yaml
# application.yml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
      max-lifetime: 1800000
      # 开启监控
      leak-detection-threshold: 60000
      metrics:
        enabled: true

management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus
  metrics:
    export:
      prometheus:
        enabled: true
```

---

## 阶段四：监控和运维（持续）

### 11. 添加 Prometheus 监控

**依赖**:
```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

**自定义指标**:
```java
@Component
public class BusinessMetrics {
    
    private final Counter marketListingCounter;
    private final Timer marketBuyTimer;
    
    public BusinessMetrics(MeterRegistry registry) {
        this.marketListingCounter = Counter.builder("market.listing.created")
            .description("市场挂单创建数量")
            .tag("type", "listing")
            .register(registry);
            
        this.marketBuyTimer = Timer.builder("market.buy.duration")
            .description("市场购买耗时")
            .register(registry);
    }
    
    public void recordListingCreated() {
        marketListingCounter.increment();
    }
    
    public void recordBuyDuration(Runnable action) {
        marketBuyTimer.record(action);
    }
}
```

---

### 12. 配置变更审计

**目标**: 记录所有配置变更

**实施**:
```java
CREATE TABLE game_config_audit (
    id BIGINT PRIMARY KEY,
    config_key VARCHAR(128) NOT NULL,
    old_value VARCHAR(255),
    new_value VARCHAR(255),
    operator_id BIGINT NOT NULL,
    operator_name VARCHAR(64) NOT NULL,
    change_reason VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_key_time (config_key, created_at)
) ENGINE=InnoDB;
```

---

## 实施时间表

| 阶段 | 时间 | 主要任务 | 预期成果 |
|-----|------|---------|----------|
| 阶段一 | 第1-2周 | 修复关键并发问题、完善异常处理 | 系统稳定性提升 |
| 阶段二 | 第3-6周 | 代码重构、添加测试 | 代码质量提升 |
| 阶段三 | 第7-14周 | 性能优化、缓存优化 | 性能提升50% |
| 阶段四 | 持续 | 监控告警、运维优化 | 可观测性完善 |

---

## 验收标准

### 阶段一
- [ ] 所有核心实体添加版本字段
- [ ] 并发测试通过率 100%
- [ ] 异常分类覆盖率 ≥90%

### 阶段二
- [ ] 前端 API 文件平均行数 <500
- [ ] 单元测试覆盖率 ≥70%
- [ ] 硬编码配置提取完成率 100%

### 阶段三
- [ ] 热点接口响应时间降低 50%
- [ ] 数据库慢查询数量 <5/天
- [ ] Redis 缓存命中率 ≥80%

### 阶段四
- [ ] 监控告警规则完善
- [ ] 配置变更审计覆盖率 100%
- [ ] 日志链路追踪覆盖率 100%
