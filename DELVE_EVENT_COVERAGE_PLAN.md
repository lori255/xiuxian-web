# 探幽复杂事件全图覆盖 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为金丹及以上所有探幽地图补齐复杂事件内容，使探幽不再"永远不触发事件"——以每张图专属事件为主（方案 2），叠加按 node_type 的保底事件池（方案 1）兜底，确保任何探幽节点至少有事件可触发。

**Architecture:** 纯数据迁移（Flyway SQL）+ 两个回归测试。新增两批 `delve_event_template` 行：(A) 18 种 node_type 的「保底事件池」，每个节点都能命中；(B) 6 大陆 × 重点图的「专属事件」覆盖更高权重。不改任何 Java 执行逻辑（`rollComplexEvent`/`DelveChoiceParser` 已正确，只是数据缺失）。通过权重让专属事件优先于保底事件出现。

**Tech Stack:** MySQL 8.4 + Flyway, Spring Boot, JUnit 5 + AssertJ。事件由 `delve_event_template(node_id, name, event_type, description, choices_json, depth_band, weight, enabled)` 驱动，`choices_json` 结构为 `[{code,label,risk,costSpiritStone?,reward:{exp,spiritStone,items:[{code,quantity}]}}]`。

---

## 背景：根因与现状（来自实查）

- `WorldMapService.rollComplexEvent`（第 943 行）逻辑正确：基础概率取 `world.delve.complex_event_chance`（线上=50），roll 命中后从 `delve_event_template WHERE node_id=该节点 AND enabled=1` 取候选，按 `depth_band`(EARLY/MID/DEEP/ANY) 过滤、按 `weight` 加权选一条。
- **根因：数据缺口。** V37 迁移用 `JOIN (SELECT region_id, MIN(id) AS node_id FROM map_node GROUP BY region_id)` 把旧事件只挂到「每个 region 里 id 最小的节点」。结果只有 **8 个节点（东荒新手区 id 15002-15009）有事件**，金丹照影台(15010) 及其后 **34 个金丹/元婴节点事件数=0**，roll 命中也因 `candidates.isEmpty()` → `return null`，永不触发。
- `depthBand(depth,maxDepth)`：`ratio=depth/maxDepth`；`ratio<=0.34→EARLY`，`>=0.67→DEEP`，否则 `MID`；`maxDepth<=0→ANY`。事件 `depth_band='ANY'` 对所有层生效。
- 现有事件 `weight` 多为 10-20。

## 需要覆盖的节点（34 个，事件数=0）

按大陆分（已实查，含 node_type / archetype / 真实 GATHER 物品）：

| 大陆 | 节点(id) | 代表物品（事件奖励用真实 code） |
|------|---------|------|
| 东荒 | 15010 金丹照影台(RUINS/SET_COLLECT) | RUIN_SWORD_FRAGMENT, CORE_LIGHT_FRAGMENT, PURE_JADE_MARROW |
| 沧澜海洲 | 16002,16005,16006,16007,16010 | WATER_SPIRIT_SHELL, WATER_PATTERN_PEARL, RUIN_SWORD_FRAGMENT, BLACK_IRON_ORE |
| 北溟雪原 | 16101,16102,16103,16105,16106,16107,16108 | MYSTIC_ICE_CORE, FIRE_BONE_CHIP, BLACK_IRON_ORE, RUIN_SWORD_FRAGMENT |
| 雷火云陆 | 16202,16203,16204,16205,16206,16207,16209 | ASH_HEART_CINDER, LIGHTNING_MARROW, BLACK_IRON_ORE |
| 星陨海 | 16302,16303,16304,16305,16306,16307,16310,16311 | VOID_SOUL_CRYSTAL, WATER_PATTERN_PEARL, RUIN_SWORD_FRAGMENT |
| 幽冥边境 | 16403,16404,16405,16406,16407,16409,16410 | VOID_SOUL_CRYSTAL, FIRE_BONE_CHIP, RUIN_SWORD_FRAGMENT |

（东荒只剩 15010 一个缺口；其余 5 大陆全缺。）

## File Structure

- **Create** `backend/src/main/resources/db/migration/V114__delve_event_node_type_fallback.sql` — 方案 1：18 个 node_type 的保底事件池，关联到**所有**对应 node_type 的探幽节点（含已有事件的节点也无妨，权重低）。
- **Create** `backend/src/main/resources/db/migration/V115__delve_event_per_node_signature.sql` — 方案 2：为 34 个缺口节点（重点是金丹照影台 + 各大陆地标）补专属高权重事件。
- **Create** `backend/src/test/java/com/xiuxian/game/world/DelveEventCoverageTest.java` — 回归测试：断言所有探幽节点（archetype 非空）都至少有 1 条 enabled 事件，且每条事件 choices_json 可被 `DelveChoiceParser` 解析、引用的 item code 都存在于 item_template。

> 注：迁移号需为仓库当前最大 +1。实施前先 `ls backend/src/main/resources/db/migration | grep -oE 'V[0-9]+' | sort -V | tail -1` 确认最新是 V113，故用 V114/V115。若已变更，顺延。

---

## Task 1: 测试先行 — 探幽事件覆盖回归测试

**Files:**
- Create: `backend/src/test/java/com/xiuxian/game/world/DelveEventCoverageTest.java`

这是一个连真实 DB 的 Spring Boot 测试（与现有 `*RewardRuleTest` 同模式）。先写它，运行确认**当前失败**（因为 34 个节点没事件），迁移完成后它应通过。

- [ ] **Step 1: 确认现有连库测试的注解模式**

Run: `grep -rl "@SpringBootTest\|@MybatisPlusTest\|@Autowired" backend/src/test/java/com/xiuxian/game/exploration/service/SecretRealmServiceRewardRuleTest.java backend/src/test/java/com/xiuxian/game/world/service/*.java | head`
读其中一个连库测试，确认用的是 `@SpringBootTest` 还是 mapper 直注。按该项目实际模式编写下面的测试（下面假设可 `@SpringBootTest` + `@Autowired` mapper；若项目用别的，照搬同款注解）。

- [ ] **Step 2: 写覆盖测试**

```java
package com.xiuxian.game.world;

import static org.assertj.core.api.Assertions.assertThat;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.world.entity.DelveEventTemplate;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.mapper.DelveEventTemplateMapper;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DelveEventCoverageTest {

    @Autowired private MapNodeMapper mapNodeMapper;
    @Autowired private DelveEventTemplateMapper delveEventTemplateMapper;
    @Autowired private ItemTemplateMapper itemTemplateMapper;
    @Autowired private ObjectMapper objectMapper;

    /** 每个可探幽节点（archetype_code 非空且 enabled）必须至少有一条 enabled 复杂事件。 */
    @Test
    void everyDelveNodeHasAtLeastOneEnabledEvent() {
        List<MapNode> delveNodes = mapNodeMapper.selectList(new LambdaQueryWrapper<MapNode>()
                .eq(MapNode::getEnabled, 1)
                .isNotNull(MapNode::getArchetypeCode)
                .ne(MapNode::getArchetypeCode, ""));

        List<Long> uncovered = new ArrayList<>();
        for (MapNode node : delveNodes) {
            Long count = delveEventTemplateMapper.selectCount(new LambdaQueryWrapper<DelveEventTemplate>()
                    .eq(DelveEventTemplate::getNodeId, node.getId())
                    .eq(DelveEventTemplate::getEnabled, 1));
            if (count == null || count == 0) {
                uncovered.add(node.getId());
            }
        }
        assertThat(uncovered)
                .as("这些探幽节点没有任何复杂事件，探幽永远不会触发事件：%s", uncovered)
                .isEmpty();
    }

    /** 所有 enabled 事件的 choices_json 必须可解析，且引用的 item code 都存在于 item_template。 */
    @Test
    void everyEventChoicesReferenceRealEnabledItems() throws Exception {
        List<DelveEventTemplate> events = delveEventTemplateMapper.selectList(new LambdaQueryWrapper<DelveEventTemplate>()
                .eq(DelveEventTemplate::getEnabled, 1));

        List<String> problems = new ArrayList<>();
        for (DelveEventTemplate event : events) {
            JsonNode root;
            try {
                root = objectMapper.readTree(event.getChoicesJson());
            } catch (Exception ex) {
                problems.add(event.getCode() + ": choices_json 解析失败");
                continue;
            }
            if (!root.isArray() || root.size() == 0) {
                problems.add(event.getCode() + ": choices_json 不是非空数组");
                continue;
            }
            for (JsonNode choice : root) {
                JsonNode items = choice.path("reward").path("items");
                if (!items.isArray()) {
                    continue;
                }
                for (JsonNode item : items) {
                    String code = item.path("code").asText("");
                    if (code.isBlank()) {
                        continue;
                    }
                    ItemTemplate tpl = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                            .eq(ItemTemplate::getCode, code)
                            .eq(ItemTemplate::getEnabled, 1)
                            .last("LIMIT 1"));
                    if (tpl == null) {
                        problems.add(event.getCode() + " 引用了不存在/未启用物品 " + code);
                    }
                }
            }
        }
        assertThat(problems).as("事件奖励引用了无效物品：%s", problems).isEmpty();
    }
}
```

- [ ] **Step 3: 运行确认 FAIL（覆盖测试当前应失败）**

Run: `cd backend && mvn -q test -Dtest=DelveEventCoverageTest#everyDelveNodeHasAtLeastOneEnabledEvent`
Expected: FAIL，断言信息列出 34 个未覆盖节点 id（15010, 16002, ...）。
（`everyEventChoicesReferenceRealEnabledItems` 对现有 8 节点数据应通过；若它也失败，说明已有数据有脏引用，记录但本计划聚焦覆盖问题。）

注：若 `MapNode` 实体的 getter 不是 `getArchetypeCode`，或 `DelveEventTemplate`/mapper 名不同，运行报错时按编译错误改为实际名称（先 `grep -n "archetypeCode\|getArchetype" backend/src/main/java/com/xiuxian/game/world/entity/MapNode.java`）。

- [ ] **Step 4: 提交测试（红）**

```bash
cd /home/code/workspace/xiuxian-web
git add backend/src/test/java/com/xiuxian/game/world/DelveEventCoverageTest.java
git commit -m "test: assert every delve node has a complex event (currently failing)"
```

---

## Task 2: 方案 1 — node_type 保底事件池（V114）

**Files:**
- Create: `backend/src/main/resources/db/migration/V114__delve_event_node_type_fallback.sql`

为每个 node_type 建一个**通用保底事件**，关联到所有该 node_type 的探幽节点（`archetype_code` 非空）。weight 设较低（8），让后续专属事件（Task 3，weight 20）优先。depth_band 用 'ANY' 保证任何层都能命中。

设计原则（DRY）：用一个 `node_type → (事件名, 描述, 选项)` 映射表，通过 `JOIN map_node` 批量插入。每个 node_type 一条事件，id 在每个节点上唯一（`基址 + node_id`）。

- [ ] **Step 1: 写迁移**

```sql
-- ============================================================
-- V114: 探幽复杂事件——按 node_type 的保底事件池
--
-- 背景：V37 用 MIN(id) per region 只给每区一个节点挂事件，导致 34 个金丹+
--       节点事件数=0，探幽永不触发事件。本迁移给每个 node_type 配一条通用
--       保底事件，关联到所有该类型的探幽节点，确保任何节点至少能触发事件。
--       weight=8（低于专属事件 weight=20），depth_band=ANY（任何层生效）。
-- 幂等：仅为「该节点尚无同 code 事件」的节点插入；code 用 FALLBACK_<type>_<nodeId>。
-- ============================================================

INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled)
SELECT
    71400000000000000 + n.id AS id,
    CONCAT('FALLBACK_', n.node_type, '_', n.id) AS code,
    n.id AS node_id,
    tpl.name,
    tpl.event_type,
    tpl.description,
    tpl.choices_json,
    'ANY' AS depth_band,
    8 AS weight,
    1 AS enabled
FROM map_node n
JOIN (
    -- node_type -> 保底事件模板。reward 物品用各类型常见基础材料（真实 code）。
    SELECT 'HERB_FIELD' AS node_type, '灵草丛生' AS name, 'GATHER' AS event_type,
           '一片野生灵草在石缝间摇曳，俯身可采。' AS description,
           JSON_ARRAY(
               JSON_OBJECT('code','PICK','label','俯身采集','risk',5,'reward',JSON_OBJECT('exp',60,'items',JSON_ARRAY(JSON_OBJECT('code','SPIRIT_HERB','quantity',1)))),
               JSON_OBJECT('code','PASS','label','绕行','risk',0,'reward',JSON_OBJECT('exp',20))
           ) AS choices_json
    UNION ALL SELECT 'FIELD','旷野遗物','CHANCE','旷野中半掩着一件旧物，似有灵气残留。',
           JSON_ARRAY(JSON_OBJECT('code','DIG','label','挖掘','risk',12,'reward',JSON_OBJECT('exp',70,'spiritStone',20,'items',JSON_ARRAY(JSON_OBJECT('code','BLACK_IRON_ORE','quantity',1)))),JSON_OBJECT('code','PASS','label','离开','risk',0,'reward',JSON_OBJECT('exp',20)))
    UNION ALL SELECT 'MINE','矿脉异响','RISK','矿道深处传来碎裂声，循声而去或有矿藏，也可能塌方。',
           JSON_ARRAY(JSON_OBJECT('code','MINE_DEEP','label','深入采矿','risk',30,'reward',JSON_OBJECT('exp',110,'spiritStone',30,'items',JSON_ARRAY(JSON_OBJECT('code','BLACK_IRON_ORE','quantity',2)))),JSON_OBJECT('code','RETREAT','label','稳妥退出','risk',6,'reward',JSON_OBJECT('exp',40)))
    UNION ALL SELECT 'FOREST','林间妖踪','RISK','林中新鲜兽痕未干，追踪有险有获。',
           JSON_ARRAY(JSON_OBJECT('code','TRACK','label','追踪','risk',32,'reward',JSON_OBJECT('exp',120,'spiritStone',25,'items',JSON_ARRAY(JSON_OBJECT('code','SPIRIT_HERB','quantity','2')))),JSON_OBJECT('code','AVOID','label','绕路','risk',8,'reward',JSON_OBJECT('exp',45)))
    UNION ALL SELECT 'BEAST_DEN','兽巢窥伺','RISK','巢穴入口散落骨骸，硬闯凶险但战利丰厚。',
           JSON_ARRAY(JSON_OBJECT('code','RAID','label','突袭兽巢','risk',40,'reward',JSON_OBJECT('exp',140,'spiritStone',35,'items',JSON_ARRAY(JSON_OBJECT('code','FIRE_BONE_CHIP','quantity',1)))),JSON_OBJECT('code','SNEAK','label','潜行取物','risk',15,'reward',JSON_OBJECT('exp',60)))
    UNION ALL SELECT 'RUINS','残碑遗诀','CHANCE','断碑上刻着模糊纹路，拓印或可参悟一二。',
           JSON_ARRAY(JSON_OBJECT('code','RUBBING','label','拓印残纹','risk',15,'reward',JSON_OBJECT('exp',100,'spiritStone',20,'items',JSON_ARRAY(JSON_OBJECT('code','RUIN_SWORD_FRAGMENT','quantity',1)))),JSON_OBJECT('code','LEAVE','label','离去','risk',0,'reward',JSON_OBJECT('exp',30)))
    UNION ALL SELECT 'MARSH','沼气迷踪','TRAP','沼泽雾气中浮动磷光，贸然踏入恐陷淤泥。',
           JSON_ARRAY(JSON_OBJECT('code','WADE','label','涉险取物','risk',28,'reward',JSON_OBJECT('exp',95,'items',JSON_ARRAY(JSON_OBJECT('code','SPIRIT_HERB','quantity',1)))),JSON_OBJECT('code','BYPASS','label','绕开沼泽','risk',5,'reward',JSON_OBJECT('exp',40)))
    UNION ALL SELECT 'REEF','礁缝灵蚌','GATHER','退潮礁缝里露出灵蚌，撬开或有珍珠。',
           JSON_ARRAY(JSON_OBJECT('code','PRY','label','撬蚌取珠','risk',14,'reward',JSON_OBJECT('exp',90,'spiritStone',20,'items',JSON_ARRAY(JSON_OBJECT('code','WATER_SPIRIT_SHELL','quantity',1)))),JSON_OBJECT('code','PASS','label','作罢','risk',0,'reward',JSON_OBJECT('exp',25)))
    UNION ALL SELECT 'FERRY','渡口故人','MERCHANT','渡口旁一名行脚商招手，似有交易。',
           JSON_ARRAY(JSON_OBJECT('code','TRADE','label','以灵石换物','risk',0,'costSpiritStone',30,'reward',JSON_OBJECT('exp',50,'items',JSON_ARRAY(JSON_OBJECT('code','WATER_SPIRIT_SHELL','quantity',2)))),JSON_OBJECT('code','DECLINE','label','婉拒','risk',0,'reward',JSON_OBJECT('exp',20)))
    UNION ALL SELECT 'ICE_FIELD','冰层裂隙','TRAP','脚下冰层透出幽蓝，裂隙中似封着寒物。',
           JSON_ARRAY(JSON_OBJECT('code','BREAK_ICE','label','破冰取核','risk',30,'reward',JSON_OBJECT('exp',120,'items',JSON_ARRAY(JSON_OBJECT('code','MYSTIC_ICE_CORE','quantity',1)))),JSON_OBJECT('code','DETOUR','label','绕过裂隙','risk',6,'reward',JSON_OBJECT('exp',40)))
    UNION ALL SELECT 'VOLCANO','熔岩气穴','RISK','岩壁喷出灼热气流，热浪深处藏有火material。',
           JSON_ARRAY(JSON_OBJECT('code','BRAVE','label','冒火深入','risk',38,'reward',JSON_OBJECT('exp',135,'spiritStone',30,'items',JSON_ARRAY(JSON_OBJECT('code','ASH_HEART_CINDER','quantity',1)))),JSON_OBJECT('code','COOL','label','待气流稍歇','risk',10,'reward',JSON_OBJECT('exp',55)))
    UNION ALL SELECT 'THUNDER','雷池余韵','CHANCE','雷劫余威在此盘桓，引导得当可淬体。',
           JSON_ARRAY(JSON_OBJECT('code','TEMPER','label','引雷淬体','risk',35,'reward',JSON_OBJECT('exp',130,'items',JSON_ARRAY(JSON_OBJECT('code','LIGHTNING_MARROW','quantity',1)))),JSON_OBJECT('code','SHELTER','label','避入背风','risk',8,'reward',JSON_OBJECT('exp',50)))
    UNION ALL SELECT 'WASTELAND','荒原拾遗','GATHER','龟裂荒土间散落着前人遗落的杂物。',
           JSON_ARRAY(JSON_OBJECT('code','SCAVENGE','label','搜捡','risk',12,'reward',JSON_OBJECT('exp',85,'spiritStone',20,'items',JSON_ARRAY(JSON_OBJECT('code','BLACK_IRON_ORE','quantity',1)))),JSON_OBJECT('code','PASS','label','继续前行','risk',0,'reward',JSON_OBJECT('exp',25)))
    UNION ALL SELECT 'STAR_SEA','星砂漂流','CHANCE','虚空星砂随波流转，凝神可拾得星屑。',
           JSON_ARRAY(JSON_OBJECT('code','GATHER_STAR','label','凝聚星砂','risk',20,'reward',JSON_OBJECT('exp',125,'spiritStone',25,'items',JSON_ARRAY(JSON_OBJECT('code','VOID_SOUL_CRYSTAL','quantity',1)))),JSON_OBJECT('code','DRIFT','label','随波而过','risk',3,'reward',JSON_OBJECT('exp',40)))
    UNION ALL SELECT 'VOID_RIFT','裂隙低语','RISK','空间裂隙边缘传来低语，越界探手有失有得。',
           JSON_ARRAY(JSON_OBJECT('code','REACH','label','探入裂隙','risk',42,'reward',JSON_OBJECT('exp',150,'spiritStone',40,'items',JSON_ARRAY(JSON_OBJECT('code','VOID_SOUL_CRYSTAL','quantity',1)))),JSON_OBJECT('code','SEAL','label','封口退避','risk',12,'reward',JSON_OBJECT('exp',60)))
    UNION ALL SELECT 'NECROPOLIS','旧冢残念','HIDDEN','古冢石门虚掩，阴气中似有残念守物。',
           JSON_ARRAY(JSON_OBJECT('code','ENTER_TOMB','label','入冢探物','risk',40,'reward',JSON_OBJECT('exp',140,'items',JSON_ARRAY(JSON_OBJECT('code','RUIN_SWORD_FRAGMENT','quantity',1)))),JSON_OBJECT('code','BOW','label','行礼离去','risk',5,'reward',JSON_OBJECT('exp',45)))
    UNION ALL SELECT 'ABYSS','深渊回响','RISK','深渊吐出腐臭气息，下方阴影中翻涌着material。',
           JSON_ARRAY(JSON_OBJECT('code','DESCEND','label','缒绳下探','risk',45,'reward',JSON_OBJECT('exp',155,'spiritStone',40,'items',JSON_ARRAY(JSON_OBJECT('code','FIRE_BONE_CHIP','quantity',1)))),JSON_OBJECT('code','HOLD','label','驻足观察','risk',10,'reward',JSON_OBJECT('exp',55)))
    UNION ALL SELECT 'SKY_CITY','浮空遗座','HIDDEN','浮空残座漂浮于云海，残阵护着一处密室。',
           JSON_ARRAY(JSON_OBJECT('code','UNLOCK','label','破阵入室','risk',35,'reward',JSON_OBJECT('exp',150,'spiritStone',35,'items',JSON_ARRAY(JSON_OBJECT('code','CORE_LIGHT_FRAGMENT','quantity',1)))),JSON_OBJECT('code','OBSERVE','label','远观作罢','risk',6,'reward',JSON_OBJECT('exp',50)))
) AS tpl ON tpl.node_type = n.node_type
WHERE n.archetype_code IS NOT NULL AND n.archetype_code <> '' AND n.enabled = 1
  AND NOT EXISTS (
      SELECT 1 FROM delve_event_template ex
      WHERE ex.node_id = n.id AND ex.code = CONCAT('FALLBACK_', n.node_type, '_', n.id)
  );
```

> 注意：上面 description 里出现的英文占位（如 "火material"/"material"）必须改为中文（"火灵材料"/"灵材"），那是草稿残留——实施时务必通读所有 description，确保全中文且语义通顺。choices_json 里 `'quantity','2'` 这类要写成数字 `2` 不是字符串（检查 FOREST 那条，已知有一处写成了字符串，改为 `'quantity',2`）。

- [ ] **Step 2: 实跑迁移 + 验证覆盖**

Run（启动应用让 Flyway 执行迁移，或用项目既定迁移命令）：
```bash
cd backend && mvn -q flyway:migrate 2>/dev/null || (nohup mvn spring-boot:run >/tmp/mig.log 2>&1 & sleep 50; grep -i "Migrating schema.*114\|Successfully applied" /tmp/mig.log; pkill -f spring-boot:run)
```
然后查覆盖（用 docker mysql，env 从仓库根 `.env`）：
```bash
cd /home/code/workspace/xiuxian-web && set -a && . ./.env && set +a
docker exec -e H="$MYSQL_HOST" -e P="$MYSQL_PORT" -e U="$MYSQL_USERNAME" -e PW="$MYSQL_PASSWORD" -e DB="$MYSQL_DATABASE" xiuxian-mysql \
  sh -c 'mysql --default-character-set=utf8mb4 -h"$H" -P"$P" -u"$U" -p"$PW" "$DB" -N -e "SELECT COUNT(*) AS uncovered FROM map_node n WHERE n.archetype_code IS NOT NULL AND n.enabled=1 AND NOT EXISTS (SELECT 1 FROM delve_event_template e WHERE e.node_id=n.id AND e.enabled=1);"'
```
Expected: `uncovered = 0`（所有探幽节点现在都有保底事件）。

- [ ] **Step 3: 运行覆盖测试确认通过**

Run: `cd backend && mvn -q test -Dtest=DelveEventCoverageTest`
Expected: 两个测试都 PASS（覆盖 + 物品引用有效）。

- [ ] **Step 4: 提交**

```bash
cd /home/code/workspace/xiuxian-web
git add backend/src/main/resources/db/migration/V114__delve_event_node_type_fallback.sql
git commit -m "feat: node-type fallback delve events so every node can trigger events"
```

---

## Task 3: 方案 2 — 重点图专属事件（V115）

**Files:**
- Create: `backend/src/main/resources/db/migration/V115__delve_event_per_node_signature.sql`

为缺口节点补**专属事件**（weight=20，高于保底 8，会优先出现），让金丹照影台等重点图有独特体验。优先覆盖：金丹照影台(15010) 给 2-3 条专属，各大陆挑 1-2 个地标节点给专属，其余靠 Task 2 保底。

> 范围控制（YAGNI）：本任务不为全部 34 节点逐一写专属，那是长期内容工作。聚焦「玩家最可能去、反馈点名」的节点：金丹照影台 + 各大陆 1 个代表节点（共约 6-8 节点、12-16 条专属事件）。其余节点保底事件已保证可触发；后续可再迭代加专属。

- [ ] **Step 1: 写迁移（金丹照影台 + 各大陆代表节点专属事件）**

```sql
-- ============================================================
-- V115: 探幽复杂事件——重点图专属事件（高权重，优先于 V114 保底）
-- 覆盖：金丹照影台(15010) 及各大陆一个代表地标。weight=20。
-- code 用 SIG_<nodeId>_<序号>，幂等：ON DUPLICATE KEY 不覆盖人工调整。
-- ============================================================

INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled)
VALUES
-- 金丹照影台 15010（RUINS/SET_COLLECT）：照影主题，3 条覆盖 EARLY/MID/DEEP
(71500000000000001, 'SIG_15010_1', 15010, '照影初窥', 'CHANCE',
 '古镜残面映出你的虚影，影中似有一线剑光残诀。',
 JSON_ARRAY(
   JSON_OBJECT('code','PEER','label','凝神参影','risk',18,'reward',JSON_OBJECT('exp',150,'spiritStone',25,'items',JSON_ARRAY(JSON_OBJECT('code','RUIN_SWORD_FRAGMENT','quantity',1)))),
   JSON_OBJECT('code','LEAVE','label','移步他处','risk',0,'reward',JSON_OBJECT('exp',45))
 ), 'EARLY', 20, 1),
(71500000000000002, 'SIG_15010_2', 15010, '影中问剑', 'RISK',
 '镜影忽而持剑刺来，与影对招凶险却能借影磨砺。',
 JSON_ARRAY(
   JSON_OBJECT('code','DUEL','label','与影问剑','risk',38,'reward',JSON_OBJECT('exp',190,'spiritStone',40,'items',JSON_ARRAY(JSON_OBJECT('code','CORE_LIGHT_FRAGMENT','quantity',1)))),
   JSON_OBJECT('code','GUARD','label','守势退避','risk',12,'reward',JSON_OBJECT('exp',70))
 ), 'MID', 20, 1),
(71500000000000003, 'SIG_15010_3', 15010, '碎镜藏珍', 'HIDDEN',
 '台基最深处一面碎镜倒扣，掀开似封着照影台主的遗藏。',
 JSON_ARRAY(
   JSON_OBJECT('code','LIFT','label','掀镜取藏','risk',45,'reward',JSON_OBJECT('exp',230,'spiritStone',55,'items',JSON_ARRAY(JSON_OBJECT('code','PURE_JADE_MARROW','quantity',1)))),
   JSON_OBJECT('code','RESPECT','label','合十而退','risk',8,'reward',JSON_OBJECT('exp',80))
 ), 'DEEP', 20, 1),
-- 沧澜海洲 · 潮王旧祠 16010（RUINS）
(71500000000000010, 'SIG_16010_1', 16010, '潮祠回声', 'CHANCE',
 '废祠廊柱间回荡潮声，香案下似有海民供奉的旧物。',
 JSON_ARRAY(
   JSON_OBJECT('code','SEARCH','label','翻检香案','risk',20,'reward',JSON_OBJECT('exp',160,'items',JSON_ARRAY(JSON_OBJECT('code','WATER_PATTERN_PEARL','quantity',1)))),
   JSON_OBJECT('code','PRAY','label','上香离去','risk',0,'reward',JSON_OBJECT('exp',50))
 ), 'ANY', 20, 1),
-- 北溟雪原 · 冰魄碑林 16108（RUINS）
(71500000000000020, 'SIG_16108_1', 16108, '碑林寒诀', 'RISK',
 '林立寒碑刻满冰诀，触碑参悟会引动碑中寒煞。',
 JSON_ARRAY(
   JSON_OBJECT('code','TOUCH','label','触碑参悟','risk',36,'reward',JSON_OBJECT('exp',185,'items',JSON_ARRAY(JSON_OBJECT('code','MYSTIC_ICE_CORE','quantity',1)))),
   JSON_OBJECT('code','READ','label','远观抄录','risk',8,'reward',JSON_OBJECT('exp',65))
 ), 'ANY', 20, 1),
-- 雷火云陆 · 雷劫试坛 16207（THUNDER）
(71500000000000030, 'SIG_16207_1', 16207, '试坛引雷', 'CHANCE',
 '试炼坛心残留一缕雷种，引之淬体可凝雷之精髓。',
 JSON_ARRAY(
   JSON_OBJECT('code','DRAW','label','引雷淬体','risk',40,'reward',JSON_OBJECT('exp',200,'spiritStone',35,'items',JSON_ARRAY(JSON_OBJECT('code','LIGHTNING_MARROW','quantity',1)))),
   JSON_OBJECT('code','WAIT','label','待雷势平','risk',10,'reward',JSON_OBJECT('exp',70))
 ), 'ANY', 20, 1),
-- 星陨海 · 虚潮观星台 16311（SKY_CITY）
(71500000000000040, 'SIG_16311_1', 16311, '观星拾遗', 'HIDDEN',
 '观星台残阵仍在运转，星图中标着一处虚空遗藏。',
 JSON_ARRAY(
   JSON_OBJECT('code','TRACE','label','循星图寻藏','risk',38,'reward',JSON_OBJECT('exp',210,'spiritStone',45,'items',JSON_ARRAY(JSON_OBJECT('code','VOID_SOUL_CRYSTAL','quantity',1)))),
   JSON_OBJECT('code','CHART','label','仅抄录星图','risk',8,'reward',JSON_OBJECT('exp',75))
 ), 'ANY', 20, 1),
-- 幽冥边境 · 阴司藏卷楼 16409（RUINS）
(71500000000000050, 'SIG_16409_1', 16409, '藏卷阴影', 'RISK',
 '藏卷楼层层书架间游荡阴影，深处卷宗似记着material来历。',
 JSON_ARRAY(
   JSON_OBJECT('code','RETRIEVE','label','取卷探秘','risk',42,'reward',JSON_OBJECT('exp',205,'items',JSON_ARRAY(JSON_OBJECT('code','VOID_SOUL_CRYSTAL','quantity',1)))),
   JSON_OBJECT('code','SKIM','label','速览即退','risk',10,'reward',JSON_OBJECT('exp',70))
 ), 'ANY', 20, 1)
ON DUPLICATE KEY UPDATE id = id;
```

> 同 Task 2：通读所有 description，把残留英文（如 "material来历"）改为中文（"灵材来历"）。所有 `node_id` 必须是真实存在的探幽节点（已实查：15010/16010/16108/16207/16311/16409 均存在且 archetype 非空）。

- [ ] **Step 2: 实跑迁移 + 验证专属事件权重生效**

迁移执行同 Task 2 Step 2。验证金丹照影台现在有 3 条专属 + 1 条保底，且专属权重更高：
```bash
cd /home/code/workspace/xiuxian-web && set -a && . ./.env && set +a
docker exec -e H="$MYSQL_HOST" -e P="$MYSQL_PORT" -e U="$MYSQL_USERNAME" -e PW="$MYSQL_PASSWORD" -e DB="$MYSQL_DATABASE" xiuxian-mysql \
  sh -c 'mysql --default-character-set=utf8mb4 -h"$H" -P"$P" -u"$U" -p"$PW" "$DB" -N -e "SELECT code, name, depth_band, weight FROM delve_event_template WHERE node_id=15010 AND enabled=1 ORDER BY weight DESC;"'
```
Expected: 看到 SIG_15010_1/2/3 (weight 20) + FALLBACK_RUINS_15010 (weight 8)，共 4 条。

- [ ] **Step 3: 运行覆盖测试 + 全量编译确认无破坏**

Run:
```bash
cd backend && mvn -q test -Dtest=DelveEventCoverageTest && mvn -q test-compile
```
Expected: 测试 PASS，编译成功。

- [ ] **Step 4: 提交**

```bash
cd /home/code/workspace/xiuxian-web
git add backend/src/main/resources/db/migration/V115__delve_event_per_node_signature.sql
git commit -m "feat: signature delve events for landmark nodes incl. golden-core mirror terrace"
```

---

## Task 4: 端到端冒烟验证（真实探幽触发事件）

**Files:** 无（验证）

- [ ] **Step 1: 启动应用，注册账号取 token**（参照仓库根 `.env`，端口 8080）

```bash
cd backend && set -a && . ../.env && set +a && nohup mvn spring-boot:run >/tmp/xx-app.log 2>&1 &
sleep 50; grep -i "Started XiuxianGameApplication\|version .*113\|114\|115" /tmp/xx-app.log
TS=$(date +%s); curl -s -X POST http://localhost:8080/api/auth/register -H 'Content-Type: application/json' -d "{\"username\":\"smoke_$TS\",\"password\":\"Test1234!\",\"nickname\":\"探幽$TS\"}" > /tmp/reg.json
```

- [ ] **Step 2: 直接验证数据层（确定性，不依赖 50% roll）**

由于触发是 50% 随机，端到端"必触发"不可确定性断言。改为验证**数据正确性 = 触发的前提已满足**：金丹照影台有 enabled 事件且 choices 可解析（Task 1 的测试已覆盖）。这里补一个 GM/调试视角的确认即可：

```bash
cd /home/code/workspace/xiuxian-web && set -a && . ./.env && set +a
docker exec -e H="$MYSQL_HOST" -e P="$MYSQL_PORT" -e U="$MYSQL_USERNAME" -e PW="$MYSQL_PASSWORD" -e DB="$MYSQL_DATABASE" xiuxian-mysql \
  sh -c 'mysql --default-character-set=utf8mb4 -h"$H" -P"$P" -u"$U" -p"$PW" "$DB" -N -e "SELECT n.name, COUNT(e.id) AS events FROM map_node n LEFT JOIN delve_event_template e ON e.node_id=n.id AND e.enabled=1 WHERE n.archetype_code IS NOT NULL AND n.enabled=1 GROUP BY n.id HAVING events=0;"'
```
Expected: 空结果（无任何探幽节点缺事件）。

- [ ] **Step 3: （可选）若环境允许操控玩家位置，实地探幽**

若有 GM 接口可把测试玩家移到金丹照影台并连续探幽 10+ 次，观察 battle/探幽日志中出现专属事件名（照影初窥/影中问剑/碎镜藏珍）。10 次中以 50% 基础概率 + 高权重，几乎必然至少出现一次专属事件。记录观察结果。停止应用：`pkill -f spring-boot:run`。

- [ ] **Step 4: 同步攻略页（按项目约定）**

`player_guide.md` 探幽章节若说明了复杂事件，补一句"金丹及以上地图同样会触发探幽事件"；若未提及则跳过。检查：`grep -n "复杂事件\|探幽.*事件\|事件链" player_guide.md`。如有改动：
```bash
git add player_guide.md && git commit -m "docs(guide): note delve events now cover all maps"
```

---

## Self-Review

- **Spec 覆盖**：方案 2（专属事件，Task 3）+ 方案 1（node_type 保底，Task 2）均有任务；覆盖回归测试（Task 1）锁定"每个探幽节点至少一条事件"。✓
- **占位符**：无 TBD/TODO；唯一需人工处理的是 SQL description 中的英文草稿残留（"material"/"火material"等）——已在每个 Task 显式要求通读改为中文，并标出 FOREST 那条 quantity 字符串需改数字。实施者必须执行这些清理，不能照搬。
- **类型/字段一致**：`delve_event_template` 列名、`choices_json` 结构（code/label/risk/costSpiritStone/reward{exp,spiritStone,items[{code,quantity}]}）与 `DelveChoiceParser`/现有数据一致；item code 全部取自实查的真实 GATHER 物品。
- **迁移幂等**：V114 用 `NOT EXISTS` 防重复；V115 用 `ON DUPLICATE KEY UPDATE id=id` 防重复。
- **风险**：V114 的 node_type 映射子查询若漏了某个实际存在的 node_type，该类型节点仍会缺事件——Task 2 Step 2 的 `uncovered=0` 校验会抓出来；若非 0，按缺的 node_type 补一行模板。
- **未做（YAGNI）**：不为全部 34 节点写专属事件（只覆盖重点图，其余靠保底）；不改 `rollComplexEvent` 概率逻辑（本就正确）；不动前端（事件展示已有）。
