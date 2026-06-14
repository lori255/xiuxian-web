# 地图节点掉落分渠道展示 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把地图节点的物品产出按真实可获取渠道（采集/搜寻/探幽/核心守关/敌踪/秘境）分类展示，所有数据实时读取执行路径同源规则表。

**Architecture:** 新建 `NodeDropChannelService` 聚合六个渠道，每个渠道复用执行路径已有的查询方法/Provider，统一过滤 `enabled=1`，不缓存。升级 `GET /world/node/node-drops` 返回分组结构。把秘境入口匹配逻辑从 `SecretRealmService` 提取为可复用组件 `SecretRealmEntranceMatcher`。

**Tech Stack:** Spring Boot, MyBatis-Plus, MySQL 8.4, JUnit 5 + AssertJ + Mockito。

设计文档：`docs/superpowers/specs/2026-06-14-node-drop-channel-display-design.md`

---

## File Structure

- **Create** `world/dto/NodeDropChannelResponse.java` — 渠道分组 DTO。
- **Create** `world/service/NodeDropChannelService.java` — 聚合六渠道的核心服务。
- **Create** `exploration/service/SecretRealmEntranceMatcher.java` — 从 SecretRealmService 提取的入口匹配组件（秘境与掉落展示共用）。
- **Modify** `exploration/service/SecretRealmService.java` — 改用 `SecretRealmEntranceMatcher`，删除私有重复方法。
- **Modify** `world/controller/WorldController.java:49-52` — `node-drops` 返回新结构。
- **Modify** `world/service/WorldMapService.java` — `nodeDrops()` 委托给 `NodeDropChannelService`；暴露 `requireNode` 复用（或 service 内部自查）。
- **Test** `world/service/NodeDropChannelServiceTest.java`
- **Test** `exploration/service/SecretRealmEntranceMatcherTest.java`
- **Modify** `world/views/WorldView.vue`（前端）— 分组渲染。

---

## Task 1: 提取秘境入口匹配组件 SecretRealmEntranceMatcher

**Files:**
- Create: `backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmEntranceMatcher.java`
- Test: `backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmEntranceMatcherTest.java`

- [ ] **Step 1: 写失败测试**

Create `backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmEntranceMatcherTest.java`:

```java
package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.world.entity.MapNode;
import org.junit.jupiter.api.Test;

class SecretRealmEntranceMatcherTest {

    private final SecretRealmEntranceMatcher matcher = new SecretRealmEntranceMatcher(new ObjectMapper());

    private MapNode node(String nodeType, long capabilities) {
        MapNode node = new MapNode();
        node.setNodeType(nodeType);
        node.setCapabilities(capabilities);
        return node;
    }

    private SecretRealmTemplate template(String entranceRuleJson) {
        SecretRealmTemplate t = new SecretRealmTemplate();
        t.setEntranceRuleJson(entranceRuleJson);
        return t;
    }

    @Test
    void nonSecretNodeNeverMatches() {
        // capabilities 不含秘境位(4) -> 不匹配
        MapNode node = node("HERB_FIELD", 0L);
        assertThat(matcher.matches(template("{\"specialLocation\":\"HERB_FIELD\"}"), node)).isFalse();
    }

    @Test
    void specialLocationMatchesSecretNode() {
        MapNode node = node("HERB_FIELD", 4L);
        assertThat(matcher.matches(template("{\"specialLocation\":\"HERB_FIELD\"}"), node)).isTrue();
    }

    @Test
    void terrainMismatchFails() {
        MapNode node = node("MINE", 4L);
        assertThat(matcher.matches(template("{\"terrain\":\"forest\"}"), node)).isFalse();
    }

    @Test
    void blankRuleMatchesAnySecretNode() {
        MapNode node = node("RUINS", 4L);
        assertThat(matcher.matches(template("{}"), node)).isTrue();
    }

    @Test
    void malformedJsonReturnsFalse() {
        MapNode node = node("RUINS", 4L);
        assertThat(matcher.matches(template("not-json"), node)).isFalse();
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `cd backend && mvn -q test -Dtest=SecretRealmEntranceMatcherTest`
Expected: 编译失败 `cannot find symbol: class SecretRealmEntranceMatcher`

- [ ] **Step 3: 写实现**

Create `backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmEntranceMatcher.java`:

```java
package com.xiuxian.game.exploration.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.world.entity.MapNode;
import org.springframework.stereotype.Component;

/**
 * 秘境入口匹配：判断某秘境模板的 entrance_tile_rule_json 是否匹配给定地图节点。
 * 从 SecretRealmService 提取，供秘境开启与掉落分渠道展示共用，保证两处判定一致。
 */
@Component
public class SecretRealmEntranceMatcher {

    private static final long SECRET_CAPABILITY_BIT = 4L;

    private final ObjectMapper objectMapper;

    public SecretRealmEntranceMatcher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean matches(SecretRealmTemplate template, MapNode node) {
        if (template == null || node == null || !isSecretNode(node)) {
            return false;
        }
        try {
            JsonNode rule = objectMapper.readTree(template.getEntranceRuleJson());
            String terrain = rule.path("terrain").asText("");
            if (!terrain.isBlank() && !terrainMatches(terrain, node)) {
                return false;
            }
            String specialLocation = rule.path("specialLocation").asText("");
            return specialLocation.isBlank() || specialMatches(specialLocation, node);
        } catch (Exception exception) {
            return false;
        }
    }

    public boolean isSecretNode(MapNode node) {
        return node != null && node.getCapabilities() != null
                && (node.getCapabilities() & SECRET_CAPABILITY_BIT) != 0;
    }

    private boolean terrainMatches(String terrain, MapNode node) {
        String nodeType = node.getNodeType() == null ? "" : node.getNodeType();
        return switch (terrain) {
            case "ruins" -> "RUINS".equals(nodeType);
            case "forest" -> "FOREST".equals(nodeType) || "HERB_FIELD".equals(nodeType);
            case "mountain" -> "MINE".equals(nodeType);
            case "water" -> "FERRY".equals(nodeType) || "PORT".equals(nodeType) || "MARSH".equals(nodeType) || "REEF".equals(nodeType);
            case "wasteland" -> "WASTELAND".equals(nodeType) || "VOLCANO".equals(nodeType);
            case "town" -> "MARKET".equals(nodeType) || "PORT".equals(nodeType);
            case "plain" -> "FIELD".equals(nodeType) || "CAVE".equals(nodeType);
            default -> false;
        };
    }

    private boolean specialMatches(String specialLocation, MapNode node) {
        String nodeType = node.getNodeType() == null ? "" : node.getNodeType();
        return switch (specialLocation) {
            case "HERB_FIELD" -> "HERB_FIELD".equals(nodeType);
            case "RUINS" -> "RUINS".equals(nodeType);
            case "CAVE" -> "CAVE".equals(nodeType);
            case "MINE" -> "MINE".equals(nodeType);
            case "TOWN", "MARKET_TOWN" -> "MARKET".equals(nodeType) || "PORT".equals(nodeType);
            case "SECRET_REALM" -> "RUINS".equals(nodeType) || "CAVE".equals(nodeType) || "VOLCANO".equals(nodeType);
            default -> specialLocation.equals(nodeType);
        };
    }
}
```

注：`MapNode.getCapabilities()` 返回 `Long`（确认字段类型；测试用 `setCapabilities(long)` 自动装箱）。若实际为 `Integer`，把常量与位运算改为 int 并用 `node.getCapabilities()`。**实现前先 `grep -n "capabilities" backend/src/main/java/com/xiuxian/game/world/entity/MapNode.java` 确认类型，按实际类型对齐。**

- [ ] **Step 4: 运行测试确认通过**

Run: `cd backend && mvn -q test -Dtest=SecretRealmEntranceMatcherTest`
Expected: PASS（5 tests）

- [ ] **Step 5: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmEntranceMatcher.java \
        backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmEntranceMatcherTest.java
git commit -m "feat: extract SecretRealmEntranceMatcher from SecretRealmService"
```

---

## Task 2: SecretRealmService 改用 SecretRealmEntranceMatcher

**Files:**
- Modify: `backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java`

- [ ] **Step 1: 注入 matcher 并替换调用**

在 `SecretRealmService` 构造器注入 `SecretRealmEntranceMatcher entranceMatcher`（加到字段与构造参数）。把两处 `entranceMatches(template, node)` 调用（约 line 116、line 371）改为 `entranceMatcher.matches(template, node)`。把 `isSecretNode(node)` 的内部调用（若 SecretRealmService 仍需要）改为 `entranceMatcher.isSecretNode(node)`，或保留本地副本——**先 `grep -n "isSecretNode" SecretRealmService.java` 确认其它使用点**；若除 entranceMatches 外无其它使用，则删除本地 `isSecretNode`。

删除 SecretRealmService 中的私有 `entranceMatches`、`terrainMatches`、`specialMatches`（已移入 matcher）。

- [ ] **Step 2: 编译**

Run: `cd backend && mvn -q compile`
Expected: BUILD SUCCESS（无 “cannot find symbol” / 无未使用方法编译错误）

- [ ] **Step 3: 跑回归测试确认秘境逻辑未坏**

Run: `cd backend && mvn -q test -Dtest='SecretRealm*Test'`
Expected: PASS（已有秘境相关测试全绿；若无相关测试则跳过此步并在提交信息注明）

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/exploration/service/SecretRealmService.java
git commit -m "refactor: SecretRealmService delegates entrance matching to matcher"
```

---

## Task 3: 新增 NodeDropChannelResponse DTO

**Files:**
- Create: `backend/src/main/java/com/xiuxian/game/world/dto/NodeDropChannelResponse.java`

- [ ] **Step 1: 写 DTO**

Create `backend/src/main/java/com/xiuxian/game/world/dto/NodeDropChannelResponse.java`:

```java
package com.xiuxian.game.world.dto;

import java.util.List;

/**
 * 地图节点某一获取渠道下的掉落物分组，用于前端按渠道分类展示。
 * channel: GATHER/SEARCH/DELVE/CORE/ENCOUNTER/SECRET_REALM
 */
public record NodeDropChannelResponse(
        String channel,
        String channelLabel,
        List<NodeDropResponse> items
) {
}
```

- [ ] **Step 2: 编译**

Run: `cd backend && mvn -q compile`
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/world/dto/NodeDropChannelResponse.java
git commit -m "feat: add NodeDropChannelResponse dto"
```

---

## Task 4: NodeDropChannelService — GATHER + DELVE 渠道

**Files:**
- Create: `backend/src/main/java/com/xiuxian/game/world/service/NodeDropChannelService.java`
- Test: `backend/src/test/java/com/xiuxian/game/world/service/NodeDropChannelServiceTest.java`

先实现采集与探幽（同底池），后续 Task 增量加 SEARCH/CORE/ENCOUNTER/SECRET_REALM。

- [ ] **Step 1: 写失败测试**

Create `backend/src/test/java/com/xiuxian/game/world/service/NodeDropChannelServiceTest.java`:

```java
package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xiuxian.game.world.dto.NodeDropChannelResponse;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class NodeDropChannelServiceTest {

    private NodeDropChannelService.GatherDropPort gatherPort = mock(NodeDropChannelService.GatherDropPort.class);

    private MapNode node(long id) {
        MapNode n = new MapNode();
        n.setId(id);
        return n;
    }

    @Test
    void gatherAndDelveShareSamePoolWithNormalizedChance() {
        when(gatherPort.gatherDrops(100L)).thenReturn(List.of(
                new NodeDropChannelService.PoolDrop("SPIRIT_HERB", "灵草", 60),
                new NodeDropChannelService.PoolDrop("BLACK_IRON_ORE", "玄铁矿", 40)
        ));
        NodeDropChannelService service = NodeDropChannelService.forTest(gatherPort);

        List<NodeDropChannelResponse> result = service.channelsFor(node(100L));

        // GATHER 与 DELVE 两组，物品与折算一致
        NodeDropChannelResponse gather = result.stream().filter(c -> c.channel().equals("GATHER")).findFirst().orElseThrow();
        NodeDropChannelResponse delve = result.stream().filter(c -> c.channel().equals("DELVE")).findFirst().orElseThrow();
        assertThat(gather.channelLabel()).isEqualTo("采集");
        assertThat(delve.channelLabel()).isEqualTo("探幽");
        assertThat(gather.items()).extracting("itemCode").containsExactly("SPIRIT_HERB", "BLACK_IRON_ORE");
        assertThat(gather.items().get(0).chancePercent()).isEqualTo(60);
        assertThat(gather.items().get(1).chancePercent()).isEqualTo(40);
        assertThat(delve.items()).extracting("itemCode").containsExactly("SPIRIT_HERB", "BLACK_IRON_ORE");
    }

    @Test
    void emptyGatherPoolReturnsNoGatherOrDelve() {
        when(gatherPort.gatherDrops(100L)).thenReturn(List.of());
        NodeDropChannelService service = NodeDropChannelService.forTest(gatherPort);

        List<NodeDropChannelResponse> result = service.channelsFor(node(100L));

        assertThat(result).noneMatch(c -> c.channel().equals("GATHER") || c.channel().equals("DELVE"));
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `cd backend && mvn -q test -Dtest=NodeDropChannelServiceTest`
Expected: 编译失败 `cannot find symbol: class NodeDropChannelService`

- [ ] **Step 3: 写实现（含 GatherDropPort 抽象与折算）**

Create `backend/src/main/java/com/xiuxian/game/world/service/NodeDropChannelService.java`:

```java
package com.xiuxian.game.world.service;

import com.xiuxian.game.world.dto.NodeDropChannelResponse;
import com.xiuxian.game.world.dto.NodeDropResponse;
import com.xiuxian.game.world.entity.MapNode;
import java.util.ArrayList;
import java.util.List;

/**
 * 聚合地图节点的所有真实可获取渠道掉落，供前端按渠道分类展示。
 * 所有渠道实时读取执行路径同源规则（enabled=1），不缓存；运营改规则下次查询即生效。
 *
 * 渠道顺序固定：GATHER/SEARCH/DELVE/CORE/ENCOUNTER/SECRET_REALM。空渠道不返回。
 */
public class NodeDropChannelService {

    /** 采集底池读取端口；探幽与采集共用同一底池。默认实现委托 MapNodeGatherDropProvider。 */
    public interface GatherDropPort {
        List<PoolDrop> gatherDrops(Long nodeId);
    }

    /** 权重制渠道的单条掉落（itemCode/itemName/weight 已是原始权重）。 */
    public record PoolDrop(String itemCode, String itemName, int weight) {}

    private final GatherDropPort gatherPort;

    public NodeDropChannelService(GatherDropPort gatherPort) {
        this.gatherPort = gatherPort;
    }

    /** 仅供单元测试构造。 */
    public static NodeDropChannelService forTest(GatherDropPort gatherPort) {
        return new NodeDropChannelService(gatherPort);
    }

    public List<NodeDropChannelResponse> channelsFor(MapNode node) {
        List<NodeDropChannelResponse> channels = new ArrayList<>();
        if (node == null || node.getId() == null) {
            return channels;
        }
        List<PoolDrop> gatherPool = gatherPort.gatherDrops(node.getId());
        List<NodeDropResponse> gatherItems = normalizeByWeight(gatherPool);
        if (!gatherItems.isEmpty()) {
            channels.add(new NodeDropChannelResponse("GATHER", "采集", gatherItems));
            // 探幽与采集同底池
            channels.add(new NodeDropChannelResponse("DELVE", "探幽", gatherItems));
        }
        return channels;
    }

    /** 按渠道内 weight 归一化为相对百分比，最低 1%。 */
    static List<NodeDropResponse> normalizeByWeight(List<PoolDrop> drops) {
        int total = drops.stream().mapToInt(PoolDrop::weight).filter(w -> w > 0).sum();
        List<NodeDropResponse> out = new ArrayList<>();
        for (PoolDrop drop : drops) {
            int chance = total <= 0 ? 0 : Math.max(1, Math.round(drop.weight() * 100.0f / total));
            out.add(new NodeDropResponse(drop.itemCode(), drop.itemName(), chance));
        }
        return out;
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

Run: `cd backend && mvn -q test -Dtest=NodeDropChannelServiceTest`
Expected: PASS（2 tests）

- [ ] **Step 5: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/world/service/NodeDropChannelService.java \
        backend/src/test/java/com/xiuxian/game/world/service/NodeDropChannelServiceTest.java
git commit -m "feat: NodeDropChannelService gather+delve channels"
```

---

## Task 5: NodeDropChannelService — SEARCH + CORE + ENCOUNTER 渠道（NPC/规则端口）

**Files:**
- Modify: `backend/src/main/java/com/xiuxian/game/world/service/NodeDropChannelService.java`
- Modify: `backend/src/test/java/com/xiuxian/game/world/service/NodeDropChannelServiceTest.java`

引入两个端口：`SkillManualDropPort`（SEARCH，读 MAP_NODE/SKILL_MANUAL 规则）与 `NpcBattleDropPort`（CORE/ENCOUNTER，读节点守关/敌踪 NPC 的 NPC/BATTLE 规则）。端口返回已折算的 `NodeDropResponse` 列表，使 service 单测无需碰 DB。

- [ ] **Step 1: 扩展测试**

在 `NodeDropChannelServiceTest` 顶部增加 mock 与构造，并新增用例（追加到类中）：

```java
    private NodeDropChannelService.SkillManualDropPort searchPort = mock(NodeDropChannelService.SkillManualDropPort.class);
    private NodeDropChannelService.NpcBattleDropPort coreNpcPort = mock(NodeDropChannelService.NpcBattleDropPort.class);

    private NodeDropChannelService fullService() {
        lenient().when(searchPort.skillManualDrops(anyLong())).thenReturn(List.of());
        lenient().when(coreNpcPort.coreDrops(anyLong())).thenReturn(List.of());
        lenient().when(coreNpcPort.encounterDrops(anyLong())).thenReturn(List.of());
        return new NodeDropChannelService(gatherPort, searchPort, coreNpcPort, secretRealmPort());
    }
```

新增用例：

```java
    @Test
    void coreAndEncounterAreSeparateChannelsWhenDifferentNpcs() {
        when(gatherPort.gatherDrops(100L)).thenReturn(List.of());
        when(coreNpcPort.coreDrops(100L)).thenReturn(List.of(
                new com.xiuxian.game.world.dto.NodeDropResponse("RUIN_SWORD_FRAGMENT", "残剑碎片", 25)));
        when(coreNpcPort.encounterDrops(100L)).thenReturn(List.of(
                new com.xiuxian.game.world.dto.NodeDropResponse("WOLF_PELT", "狼皮", 50)));
        NodeDropChannelService service = fullServiceWithGather();

        List<NodeDropChannelResponse> result = service.channelsFor(node(100L));

        assertThat(result).extracting(NodeDropChannelResponse::channel).contains("CORE", "ENCOUNTER");
    }

    @Test
    void coreMergedIntoEncounterWhenSameDrops() {
        // 核心回退到 WORLD_NODE 时核心与敌踪是同一 NPC，coreDrops 端口返回空表示已合并
        when(gatherPort.gatherDrops(100L)).thenReturn(List.of());
        when(coreNpcPort.coreDrops(100L)).thenReturn(List.of());
        when(coreNpcPort.encounterDrops(100L)).thenReturn(List.of(
                new com.xiuxian.game.world.dto.NodeDropResponse("WOLF_PELT", "狼皮", 50)));
        NodeDropChannelService service = fullServiceWithGather();

        List<NodeDropChannelResponse> result = service.channelsFor(node(100L));

        assertThat(result).noneMatch(c -> c.channel().equals("CORE"));
        assertThat(result).anyMatch(c -> c.channel().equals("ENCOUNTER"));
    }
```

并把 Task4 已有两个用例的 `NodeDropChannelService.forTest(gatherPort)` 调用替换为新 helper：

```java
    private NodeDropChannelService fullServiceWithGather() {
        lenient().when(searchPort.skillManualDrops(anyLong())).thenReturn(List.of());
        lenient().when(coreNpcPort.coreDrops(anyLong())).thenReturn(List.of());
        lenient().when(coreNpcPort.encounterDrops(anyLong())).thenReturn(List.of());
        return new NodeDropChannelService(gatherPort, searchPort, coreNpcPort, secretRealmPort());
    }

    private NodeDropChannelService.SecretRealmDropPort secretRealmPort() {
        NodeDropChannelService.SecretRealmDropPort port = mock(NodeDropChannelService.SecretRealmDropPort.class);
        lenient().when(port.secretRealmDrops(any())).thenReturn(List.of());
        return port;
    }
```

把 Task4 两个用例里的 `NodeDropChannelService.forTest(gatherPort)` 改为 `fullServiceWithGather()`。

- [ ] **Step 2: 运行测试确认失败**

Run: `cd backend && mvn -q test -Dtest=NodeDropChannelServiceTest`
Expected: 编译失败（缺少新端口接口与 4 参构造）

- [ ] **Step 3: 扩展实现**

把 `NodeDropChannelService` 替换为完整四端口版本：

```java
package com.xiuxian.game.world.service;

import com.xiuxian.game.world.dto.NodeDropChannelResponse;
import com.xiuxian.game.world.dto.NodeDropResponse;
import com.xiuxian.game.world.entity.MapNode;
import java.util.ArrayList;
import java.util.List;

/**
 * 聚合地图节点的所有真实可获取渠道掉落，供前端按渠道分类展示。
 * 所有渠道实时读取执行路径同源规则（enabled=1），不缓存；运营改规则下次查询即生效。
 * 渠道顺序固定：GATHER/SEARCH/DELVE/CORE/ENCOUNTER/SECRET_REALM。空渠道不返回。
 */
public class NodeDropChannelService {

    public interface GatherDropPort { List<PoolDrop> gatherDrops(Long nodeId); }
    public interface SkillManualDropPort { List<NodeDropResponse> skillManualDrops(Long nodeId); }
    public interface NpcBattleDropPort {
        /** 核心守关 NPC 掉落；若核心回退为普通敌踪 NPC（与 ENCOUNTER 同 NPC）应返回空表示合并。 */
        List<NodeDropResponse> coreDrops(Long nodeId);
        List<NodeDropResponse> encounterDrops(Long nodeId);
    }
    public interface SecretRealmDropPort { List<NodeDropResponse> secretRealmDrops(MapNode node); }

    public record PoolDrop(String itemCode, String itemName, int weight) {}

    private final GatherDropPort gatherPort;
    private final SkillManualDropPort searchPort;
    private final NpcBattleDropPort npcPort;
    private final SecretRealmDropPort secretRealmPort;

    public NodeDropChannelService(GatherDropPort gatherPort, SkillManualDropPort searchPort,
                                  NpcBattleDropPort npcPort, SecretRealmDropPort secretRealmPort) {
        this.gatherPort = gatherPort;
        this.searchPort = searchPort;
        this.npcPort = npcPort;
        this.secretRealmPort = secretRealmPort;
    }

    public List<NodeDropChannelResponse> channelsFor(MapNode node) {
        List<NodeDropChannelResponse> channels = new ArrayList<>();
        if (node == null || node.getId() == null) {
            return channels;
        }
        Long nodeId = node.getId();

        List<NodeDropResponse> gatherItems = normalizeByWeight(gatherPort.gatherDrops(nodeId));
        if (!gatherItems.isEmpty()) {
            channels.add(new NodeDropChannelResponse("GATHER", "采集", gatherItems));
        }
        addIfNotEmpty(channels, "SEARCH", "搜寻", searchPort.skillManualDrops(nodeId));
        if (!gatherItems.isEmpty()) {
            channels.add(new NodeDropChannelResponse("DELVE", "探幽", gatherItems));
        }
        addIfNotEmpty(channels, "CORE", "核心守关", npcPort.coreDrops(nodeId));
        addIfNotEmpty(channels, "ENCOUNTER", "敌踪", npcPort.encounterDrops(nodeId));
        addIfNotEmpty(channels, "SECRET_REALM", "秘境", secretRealmPort.secretRealmDrops(node));
        return channels;
    }

    private void addIfNotEmpty(List<NodeDropChannelResponse> channels, String channel, String label, List<NodeDropResponse> items) {
        if (items != null && !items.isEmpty()) {
            channels.add(new NodeDropChannelResponse(channel, label, items));
        }
    }

    static List<NodeDropResponse> normalizeByWeight(List<PoolDrop> drops) {
        int total = drops.stream().mapToInt(PoolDrop::weight).filter(w -> w > 0).sum();
        List<NodeDropResponse> out = new ArrayList<>();
        for (PoolDrop drop : drops) {
            int chance = total <= 0 ? 0 : Math.max(1, Math.round(drop.weight() * 100.0f / total));
            out.add(new NodeDropResponse(drop.itemCode(), drop.itemName(), chance));
        }
        return out;
    }
}
```

注：删除了 Task4 的 `forTest(...)` 单端口工厂（已被四参构造替代）。

- [ ] **Step 4: 运行测试确认通过**

Run: `cd backend && mvn -q test -Dtest=NodeDropChannelServiceTest`
Expected: PASS（4 tests）

- [ ] **Step 5: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/world/service/NodeDropChannelService.java \
        backend/src/test/java/com/xiuxian/game/world/service/NodeDropChannelServiceTest.java
git commit -m "feat: NodeDropChannelService search/core/encounter/secret ports"
```

---

## Task 6: 端口实现 + 接到 WorldMapService（真实数据接线）

**Files:**
- Modify: `backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java`

WorldMapService 已持有所需依赖（`mapNodeGatherDropProvider`、`dropRuleMapper`、`dropRuleItemMapper`、`itemTemplateMapper`、`mapNodeNpcEncounterMapper`、`npcTemplateMapper`、`secretRealmTemplateMapper`?、`objectMapper`、`SecretRealmEntranceMatcher`、两个秘境 reward provider）。本任务在 WorldMapService 内提供四个端口的实现（匿名内部类或私有方法引用），构造 `NodeDropChannelService` 并让 `nodeDrops()` 委托。

注意：WorldMapService **当前没有** `secretRealmTemplateMapper`、`SecretRealmEntranceMatcher`、两个秘境 reward provider、`DropRuleMapper`、`DropRuleItemMapper` 的字段——**实现前 grep 确认**，缺哪个就加到字段+构造参数（Spring 自动注入）。已确认存在：`mapNodeGatherDropProvider`、`itemTemplateMapper`、`mapNodeNpcEncounterMapper`、`npcTemplateMapper`、`objectMapper`。

- [ ] **Step 1: 加缺失依赖字段与构造参数**

先运行确认：
```bash
cd backend && grep -nE "dropRuleMapper|dropRuleItemMapper|secretRealmTemplateMapper|secretRealmEntranceMatcher|SecretRealmStepRewardRuleProvider|SecretRealmFirstClearRewardRuleProvider" src/main/java/com/xiuxian/game/world/service/WorldMapService.java
```
对每个缺失项：加 `private final <Type> <name>;` 字段，并加入构造器参数列表与赋值。所需类型与构造参数名：
- `com.xiuxian.game.drop.mapper.DropRuleMapper dropRuleMapper`
- `com.xiuxian.game.drop.mapper.DropRuleItemMapper dropRuleItemMapper`
- `com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper secretRealmTemplateMapper`
- `com.xiuxian.game.exploration.service.SecretRealmEntranceMatcher secretRealmEntranceMatcher`
- `com.xiuxian.game.reward.service.SecretRealmStepRewardRuleProvider secretRealmStepRewardRuleProvider`
- `com.xiuxian.game.reward.service.SecretRealmFirstClearRewardRuleProvider secretRealmFirstClearRewardRuleProvider`

加对应 import。

- [ ] **Step 2: 增加端口实现与 NodeDropChannelService 构造私有方法**

在 WorldMapService 内新增（放在 `nodeDrops` 附近）：

```java
    private NodeDropChannelService nodeDropChannelService() {
        return new NodeDropChannelService(
                // GATHER 底池：复用采集执行同方法
                nodeId -> mapNodeGatherDropProvider.enabledGatherDrops(nodeId).stream()
                        .map(d -> new NodeDropChannelService.PoolDrop(d.itemCode(), d.itemName(), d.weight()))
                        .toList(),
                // SEARCH：MAP_NODE / SKILL_MANUAL
                nodeId -> channelItemDrops("MAP_NODE", nodeId, "SKILL_MANUAL"),
                // CORE / ENCOUNTER：守关 / 敌踪 NPC 的 NPC/BATTLE 掉落
                new NodeDropChannelService.NpcBattleDropPort() {
                    @Override public java.util.List<NodeDropResponse> coreDrops(Long nodeId) { return coreNpcDrops(nodeId); }
                    @Override public java.util.List<NodeDropResponse> encounterDrops(Long nodeId) { return encounterNpcDrops(nodeId); }
                },
                // SECRET_REALM：匹配秘境的 reward_rule
                this::secretRealmDropsForNode
        );
    }
```

新增辅助方法（同类内）：

```java
    /** 读 owner/channel 下所有 enabled 掉落项，按 weight 归一化为百分比。物品名来自 item_template。 */
    private List<NodeDropResponse> channelItemDrops(String ownerType, Long ownerId, String channel) {
        List<com.xiuxian.game.drop.entity.DropRule> rules =
                dropRuleMapper.selectEnabledRulesByOwnerAndChannel(ownerType, ownerId, channel);
        List<NodeDropChannelService.PoolDrop> pool = new ArrayList<>();
        for (com.xiuxian.game.drop.entity.DropRule rule : rules) {
            for (com.xiuxian.game.drop.entity.DropRuleItem item : dropRuleItemMapper.selectEnabledItemsByRuleId(rule.getId())) {
                if (!"ITEM".equals(item.getTargetType()) || item.getTargetCode() == null || item.getTargetCode().isBlank()) continue;
                int weight = item.getWeight() == null ? 0 : item.getWeight();
                pool.add(new NodeDropChannelService.PoolDrop(item.getTargetCode(), itemName(item.getTargetCode()), Math.max(0, weight)));
            }
        }
        return NodeDropChannelService.normalizeByWeight(pool);
    }

    /** NPC 战斗掉落：probability 非空取独立概率，否则按规则内 weight 归一化；多 NPC/规则合并取较高概率。 */
    private List<NodeDropResponse> npcBattleDrops(java.util.List<Long> npcIds) {
        java.util.Map<String, NodeDropResponse> byCode = new java.util.LinkedHashMap<>();
        for (Long npcId : npcIds) {
            for (com.xiuxian.game.drop.entity.DropRule rule :
                    dropRuleMapper.selectEnabledRulesByOwnerAndChannel("NPC", npcId, "BATTLE")) {
                java.util.List<com.xiuxian.game.drop.entity.DropRuleItem> items =
                        dropRuleItemMapper.selectEnabledItemsByRuleId(rule.getId());
                int weightTotal = items.stream()
                        .filter(i -> i.getProbability() == null)
                        .mapToInt(i -> i.getWeight() == null ? 0 : Math.max(0, i.getWeight()))
                        .sum();
                for (com.xiuxian.game.drop.entity.DropRuleItem item : items) {
                    if (!"ITEM".equals(item.getTargetType()) || item.getTargetCode() == null || item.getTargetCode().isBlank()) continue;
                    int chance;
                    if (item.getProbability() != null) {
                        chance = Math.max(1, Math.round(item.getProbability().floatValue() * 100));
                    } else {
                        int w = item.getWeight() == null ? 0 : Math.max(0, item.getWeight());
                        chance = weightTotal <= 0 ? 0 : Math.max(1, Math.round(w * 100.0f / weightTotal));
                    }
                    String code = item.getTargetCode();
                    NodeDropResponse existing = byCode.get(code);
                    if (existing == null || chance > existing.chancePercent()) {
                        byCode.put(code, new NodeDropResponse(code, itemName(code), chance));
                    }
                }
            }
        }
        return new ArrayList<>(byCode.values());
    }

    private List<NodeDropResponse> coreNpcDrops(Long nodeId) {
        java.util.List<Long> coreIds = npcEncounters(nodeId, "WORLD_NODE_CORE").stream()
                .map(MapNodeNpcEncounter::getNpcTemplateId).distinct().toList();
        if (coreIds.isEmpty()) {
            // 核心回退到普通敌踪 -> 与 ENCOUNTER 同 NPC，返回空表示合并到 ENCOUNTER
            return List.of();
        }
        return npcBattleDrops(coreIds);
    }

    private List<NodeDropResponse> encounterNpcDrops(Long nodeId) {
        java.util.List<Long> ids = npcEncounters(nodeId, "WORLD_NODE").stream()
                .map(MapNodeNpcEncounter::getNpcTemplateId).distinct().toList();
        return npcBattleDrops(ids);
    }

    private List<NodeDropResponse> secretRealmDropsForNode(MapNode node) {
        java.util.Map<String, NodeDropResponse> byCode = new java.util.LinkedHashMap<>();
        for (com.xiuxian.game.exploration.entity.SecretRealmTemplate template :
                secretRealmTemplateMapper.selectList(new LambdaQueryWrapper<com.xiuxian.game.exploration.entity.SecretRealmTemplate>()
                        .eq(com.xiuxian.game.exploration.entity.SecretRealmTemplate::getEnabled, 1))) {
            if (!secretRealmEntranceMatcher.matches(template, node)) continue;
            java.util.List<com.xiuxian.game.reward.model.RewardGrantTargetCommand> targets = new ArrayList<>();
            int stepCount = template.getStepCount() == null ? 0 : template.getStepCount();
            for (int step = 1; step <= stepCount; step++) {
                targets.addAll(secretRealmStepRewardRuleProvider.targetsForStep(template, step));
            }
            targets.addAll(secretRealmFirstClearRewardRuleProvider.targetsForFirstClear(template));
            for (com.xiuxian.game.reward.model.RewardGrantTargetCommand t : targets) {
                if (!"ITEM".equals(t.targetType()) || t.targetCode() == null || t.targetCode().isBlank()) continue;
                byCode.putIfAbsent(t.targetCode(), new NodeDropResponse(t.targetCode(), itemName(t.targetCode()), 100));
            }
        }
        return new ArrayList<>(byCode.values());
    }

    private String itemName(String code) {
        ItemTemplate tpl = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .eq(ItemTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        return tpl == null || tpl.getName() == null ? code : tpl.getName();
    }
```

注：`itemName` 逐条查询足够（节点掉落项数量小）。如担心 N+1，可后续优化批量查询；当前 YAGNI。

- [ ] **Step 3: 修改 nodeDrops 返回类型为分渠道**

把现有 `public List<NodeDropResponse> nodeDrops(Long nodeId)`（约 line 300）整体替换为：

```java
    public List<NodeDropChannelResponse> nodeDrops(Long nodeId) {
        MapNode node = requireNode(nodeId);
        return nodeDropChannelService().channelsFor(node);
    }
```

加 import `com.xiuxian.game.world.dto.NodeDropChannelResponse;`。

- [ ] **Step 4: 编译**

Run: `cd backend && mvn -q compile`
Expected: BUILD SUCCESS

- [ ] **Step 5: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java
git commit -m "feat: wire NodeDropChannelService into WorldMapService.nodeDrops"
```

---

## Task 7: 升级 Controller 返回类型

**Files:**
- Modify: `backend/src/main/java/com/xiuxian/game/world/controller/WorldController.java:49-52`

- [ ] **Step 1: 改返回类型**

把：
```java
    @GetMapping("/node-drops")
    public ApiResponse<List<NodeDropResponse>> nodeDrops(@RequestParam Long nodeId) {
        return ApiResponse.ok(worldMapService.nodeDrops(nodeId));
    }
```
改为：
```java
    @GetMapping("/node-drops")
    public ApiResponse<List<NodeDropChannelResponse>> nodeDrops(@RequestParam Long nodeId) {
        return ApiResponse.ok(worldMapService.nodeDrops(nodeId));
    }
```
加 import `com.xiuxian.game.world.dto.NodeDropChannelResponse;`（若旧 `NodeDropResponse` import 不再使用则删除）。

- [ ] **Step 2: 编译**

Run: `cd backend && mvn -q compile`
Expected: BUILD SUCCESS

- [ ] **Step 3: 全量编译测试确认无破坏**

Run: `cd backend && mvn -q test-compile`
Expected: BUILD SUCCESS（确认没有其他调用方依赖旧 `nodeDrops` 返回类型；若有编译错误，按新类型修正调用方）

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/xiuxian/game/world/controller/WorldController.java
git commit -m "feat: node-drops endpoint returns channel-grouped drops"
```

---

## Task 8: 冒烟测试（真实 DB）

**Files:** 无（验证）

- [ ] **Step 1: 启动应用（连本地容器 DB）**

Run: `cd backend && mvn -q spring-boot:run`（后台运行）
Expected: 应用启动，Flyway 迁移到最新版本无错误。

- [ ] **Step 2: 选一个有采集+核心+秘境的节点查询**

先取一个秘境入口节点 id（如 RUINS/HERB_FIELD 类型且 capabilities 含秘境位）。Run:
```bash
curl -s "http://localhost:8080/world/node-drops?nodeId=<NODE_ID>" -H "Authorization: Bearer <TOKEN>" | jq
```
Expected: 返回多个渠道分组（至少 GATHER+DELVE；若该节点配置了核心 NPC/秘境则含 CORE/SECRET_REALM），每组 items 与 DB 规则一致。

- [ ] **Step 3: 动态性验证 — 改 weight**

在 DB 改某 `drop_rule_item.weight`（GATHER 渠道），再次 curl，确认对应 GATHER/DELVE 的 chancePercent 随之变化（无需重启，无缓存）。

- [ ] **Step 4: 动态性验证 — 新增 NPC 掉落**

给该节点核心/敌踪 NPC 新增一条 `drop_rule_item`（NPC/BATTLE），再次 curl，确认 CORE/ENCOUNTER 出现新物品。

- [ ] **Step 5: 记录结果并停止应用**

把 curl 输出与 DB 对照结论记录在提交信息或 PR 描述。停止 `spring-boot:run`。

---

## Task 9: 前端分组渲染（WorldView.vue）

**Files:**
- Modify: `frontend/src/views/WorldView.vue`
- Modify: 相关类型定义（`NodeDrop` → `NodeDropChannel`）

- [ ] **Step 1: 更新类型**

先定位类型定义：`cd frontend && grep -rn "NodeDrop" src/`。把 `NodeDrop` 类型扩展/替换为：
```ts
type NodeDropItem = { itemCode: string; itemName: string; chancePercent: number }
type NodeDropChannel = { channel: string; channelLabel: string; items: NodeDropItem[] }
```
把 `const nodeDrops = ref<NodeDrop[]>([])` 改为 `const nodeDrops = ref<NodeDropChannel[]>([])`。

- [ ] **Step 2: 更新 drops 抽屉模板为分组渲染**

定位 drops 抽屉模板（`grep -n "nodeDrops" src/views/WorldView.vue` 找到渲染处）。改为按渠道分组：每个渠道渲染一个小标题 `channelLabel`，下面列 `item.itemName` + `item.chancePercent + '%'`。保持简洁，无额外说明文字。示例结构：
```html
<div v-for="ch in nodeDrops" :key="ch.channel" class="drop-channel">
  <div class="drop-channel-title">{{ ch.channelLabel }}</div>
  <div v-for="it in ch.items" :key="it.itemCode" class="drop-item">
    <span>{{ it.itemName }}</span><span>{{ it.chancePercent }}%</span>
  </div>
</div>
```

- [ ] **Step 3: 前端构建/类型检查**

Run: `cd frontend && npm run build`（或项目用的 `npm run type-check`）
Expected: 构建成功，无类型错误。

- [ ] **Step 4: 提交**

```bash
git add frontend/src/views/WorldView.vue
git commit -m "feat(world): render node drops grouped by channel"
```

---

## Self-Review 结果

- **Spec 覆盖**：六渠道（GATHER/SEARCH/DELVE/CORE/ENCOUNTER/SECRET_REALM）→ Task4-6；空渠道不返回 → Task5 用例；CORE/ENCOUNTER 合并 → Task5+Task6 `coreNpcDrops` 返回空逻辑；实时无缓存 → 端口每次查库 + Task8 动态验证；前端简洁分组 → Task9。
- **占位符**：无 TBD/TODO；每个代码步骤含完整代码。
- **类型一致**：`PoolDrop`/`NodeDropResponse`/`NodeDropChannelResponse` 跨任务一致；端口方法名 `gatherDrops/skillManualDrops/coreDrops/encounterDrops/secretRealmDrops` 一致；`normalizeByWeight` 在 Task4 定义、Task6 复用名称一致。
- **已知需现场确认项（已在步骤中标注 grep）**：`MapNode.capabilities` 类型；WorldMapService 现有依赖字段；旧 `NodeDropResponse` import 清理；前端 `NodeDrop` 类型位置。
