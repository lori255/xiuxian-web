# Phase 1 · 化神纵切 — 实现计划

> **For agentic workers:** 执行用 superpowers:executing-plans。内容生产以 Phase 0 校验器为安全网（ObtainabilityValidator/MonsterCurveProbe/BalanceProbe 全绿 + 全量 mvn test），增量提交。

**Goal:** 为化神境界（序号4，g=37–45）补齐五维内容（技能/装备/丹药/材料/地图/资源）+ 怪物 + 获取闭环 + 突破激活，使玩家从元婴突破化神后有完整可玩、平衡、闭环的内容，并能继续向炼虚推进。

**Architecture:** 纯数据（迁移 V127+）。沿用既有表与约定，零 `switch(realm)`。技能玉简来源靠 `SkillManualProvisioningService` 启动自动生成（只需写 skill+skill_effect+`skill.manual.*.SOUL_FORMATION` 键）。装备/丹药效果走 `effect_rule`/`effect_rule_item`。怪物四维由 Phase 0 `canonical(g)×role_coeff` 算出（过 MonsterCurveProbe）。

**护栏复述（父 spec §2）：** ①平衡—四维落 canonical 曲线，Balance/MonsterCurveProbe 绿；②可扩展—全数据、零硬编码；③完整—每样新增可拥有物经 ObtainabilityValidator 零孤儿、无 PLACEHOLDER 残留；④Read-Before-Write—已读：item_template/effect_rule/effect_rule_item/skill/skill_effect/recipe_*/npc_template/map_*/drop_rule_item/sect_shop_item 真实结构（见 Phase 0 勘察 + 本计划"已读证据"）。

---

## 已读证据（Read-Before-Write，file:line / 探针）
- item_template 线上列：`id,code,name,item_type,rarity,realm_required,description,enabled`（无 effect_json）。
- 装备/丹药效果：`effect_rule(owner_type='ITEM',owner_code,effect_scope='EQUIPMENT'|'USABLE_ITEM',effect_mode='APPLY_ALL')` + `effect_rule_item`。装备样例 NASCENT_VOID_BLADE：EQUIPMENT_SLOT(value_type=CODE,target_code=WEAPON)+STAT_BONUS(ATTACK FLAT 28)(MP FLAT 24)。丹药 CORE_BREAKTHROUGH_PILL：ADD_EXP FLAT 241 + RESTORE_MP PERCENT 44。槽位：WEAPON/ARMOR/TALISMAN/BOOTS。
- skill 列含 learn_exp/learn_spirit_stone/upgrade_exp_base/upgrade_spirit_stone_base；element∈METAL/WOOD/WATER/FIRE/EARTH/THUNDER/WIND/ICE/MIXED；type∈ATTACK/DEFENSE/CONTROL/SUPPORT/PASSIVE。skill_effect 见 V56 模式。
- **SkillManualProvisioningService** `@EventListener(ApplicationReadyEvent)` 启动时为每个 skill 自动生成玉简 item(id=100000+skill_id)+skill_manual+sect_shop_item+merchant_offer+drop，读 `skill.manual.*.<realm>` 键；幂等（若无则插）。→ **技能只需写 skill+skill_effect + 5 个 game_config 键，玉简生态自动生成**。
- recipe：`recipe_template(profession_code∈ALCHEMY/ARTIFACT/TALISMAN, min_level, usage_tags_json, success_rate_json={"base":100}, profession_exp)` + `recipe_input(recipe_id,item_template_id,quantity)` + `recipe_output(同)`。
- npc_template：`code,name,npc_type,realm,realm_level,max_hp,max_mp,attack,defense,decision_tree_json,...`；npc_skill(npc_template_id,skill_id,ordinal)。
- equipment 强化/修理材料键：`equipment.upgrade.material_code.<REALM>`/`equipment.repair.material_code.<REALM>`。

## ID 段（见 phase0-system-coverage-matrix §3）
skill 24000–24999；item_template 64000–65999；npc_template 34000–34999；map_region/node 17400–17499；secret_realm 9400–9499；world_boss 13400–13499；recipe 84000–84999；effect_rule 用 7400_0000_0000_64xxx 区段（避开既有）。突破占位丹 60001 已存在（本期激活）。

## 怪物四维口径（MonsterCurveProbe 强制）
`g=combatLevel(SOUL_FORMATION, layer)=36+layer`（layer 1..9 → g 37..45）。四维 = `canonical(g)×role_coeff`（MONSTER 1.0/ELITE 1.3/GUARDIAN 1.6/BOSS 3.0），容差 12%。canonical 参考：g37=[400+? 实算]，用 MonsterCurveProbe 反推填值。**严禁手填脱曲线死值。**

---

# 任务分解（每步独立提交，校验器把关）

### Task 1: V127 化神地图 + 材料 + 资源采集闭环
**Files:** `db/migration/V127__soul_formation_map_and_materials.sql`
- `map_region`(id 17400, min_realm=SOUL_FORMATION, 化神大洲名)。
- `map_node` ×4（id 17401–17404, region 17400, 类型含 HERB_FIELD/MINE/FOREST/RUINS 以覆盖 delve archetype），含 `archetype_code`、`map_node_resource_tag`、`map_node_encounter_tag`。
- `map_route`/传送：从既有最高境界洲（元婴洲）接一条路线到化神洲（枢纽接入）。
- 化神材料 ×4（item_template MATERIAL，realm_required=SOUL_FORMATION，rarity 梯度）：炼器材(强化)、炼丹草、制符砂、突破主材。
- `drop_rule`(owner_type=MAP_NODE, GATHER 通道) + `drop_rule_item`(target_code=材料 code) 挂 4 节点 → 材料可采集。
- 每个 delve 节点 ≥1 `delve_event_template`（DelveEventCoverageTest 强制）。
- **校验**：DelveEventCoverageTest 绿；材料有 GATHER 入边。

### Task 2: V128 化神技能集 + skill_effect + 玉简配置键
**Files:** `db/migration/V128__soul_formation_skills.sql`
- skill ×~12（id 24001–24012）覆盖元素×类型矩阵（攻/防/控/辅/被动各若干，元素分散），realm_required=SOUL_FORMATION，learn_exp/灵石按元婴档×~1.6 梯度。
- skill_effect：每个技能对应效果行（ATTACK→ON_HIT DAMAGE；CONTROL→+STUN；PASSIVE→STAT_BONUS；SUPPORT→HEAL/SHIELD）。
- game_config：`skill.manual.{sect_contribution_base,pool_chance_percent,rarity_weight,world_node_code,world_drop_weight}.SOUL_FORMATION`（Phase 0 V126 若未含则补；world_node_code 指向 Task1 化神节点）。
- **校验**：启动后 SkillManualProvisioningService 自动生成玉简+来源；ObtainabilityValidator 化神玉简有入边。

### Task 3: V129 化神装备整套 + effect_rule
**Files:** `db/migration/V129__soul_formation_equipment.sql`
- item_template EQUIPMENT ×4（每槽位 1：WEAPON/ARMOR/TALISMAN/BOOTS，id 64100–64103，rarity 梯度），realm_required=SOUL_FORMATION。
- effect_rule(EQUIPMENT) + effect_rule_item（EQUIPMENT_SLOT + STAT_BONUS）。四维按装备 tier 曲线（`equipment.tier_ratio=1.9` × 元婴装备量级；具体值过 MonsterCurveProbe 装备校验口径/人工对照）。
- game_config：`equipment.upgrade.material_code.SOUL_FORMATION` / `equipment.repair.material_code.SOUL_FORMATION` = Task1 炼器材 code。
- 获取入边：装备由怪掉落(drop_rule)或配方(Task5)或宗门商店。

### Task 4: V130 化神丹药 + effect_rule + 突破丹激活
**Files:** `db/migration/V130__soul_formation_pills.sql`
- item_template PILL ×~4：疗伤(HEAL_HP%)、回灵(RESTORE_MP%)、修为(ADD_EXP)、突破（**激活已有占位 60001 SOUL_FORMATION_BREAKTHROUGH_PILL**：补 effect_rule + 获取入边）。
- effect_rule(USABLE_ITEM) + effect_rule_item。
- **将 breakthrough_requirement(source_realm=NASCHANT_SOUL→化神突破料 60001) status 改 ACTIVE**（占位转实，前提：60001 经 Task5 配方/掉落可达）。

### Task 5: V131 化神配方（副业闭环）
**Files:** `db/migration/V131__soul_formation_recipes.sql`
- recipe_template ×~6（ALCHEMY 炼丹药含突破丹、ARTIFACT 炼装备、TALISMAN 制符）+ recipe_input（吃化神材料，**不跨级 fallback**）+ recipe_output（产 Task3/4 装备/丹药/突破丹）。
- min_level 对应化神（参考元婴档）。
- **校验**：突破丹 60001 有 recipe_output 入边 → ObtainabilityValidator 不再标 PLACEHOLDER。

### Task 6: V132 化神怪物 + npc_skill + 节点遭遇
**Files:** `db/migration/V132__soul_formation_monsters.sql`
- npc_template ×~10（id 34001–34010），realm=SOUL_FORMATION，realm_level 1..9 分布（小怪/精英/守关/Boss），四维=canonical(g)×role_coeff（**先跑 MonsterCurveProbe 反推确切值**）。
- npc_skill：挂化神技能（攻/控/被动轮转），decision_tree_json。
- `map_node_npc_encounter`：把怪挂到 Task1 节点。
- 怪 drop_table/drop_rule：掉化神材料/装备/丹药（补全获取入边）。
- **校验**：MonsterCurveProbe(化神) 绿。

### Task 7: V133 获取来源齐套 + 经济（宗门商店/坊市/突破奖励）
**Files:** `db/migration/V133__soul_formation_economy.sql`
- sect_shop_item：化神装备/丹药/材料（sect_level_required 在 1–10 内分配）。
- 必要的 merchant/auction（可选）。
- 确保每样化神可拥有物 ≥1 入边（ObtainabilityValidator 零孤儿）。

### Task 8: 矩阵其余系统（按 §12.1 逐项交付或显式标注本期不涉及）
- 世界Boss/秘境(difficulty_grade)/周本/灵宠/成就(target_realm)/称号(min_realm)：本期至少交付 1 化神世界Boss + 1 化神秘境（min_realm=SOUL_FORMATION，难度档），其余显式标注"随后续补"。

### Task 9: 前端 + 攻略 + 验收
- 前端 format.ts 已含化神（Phase 0）。攻略页补化神章节要点。
- DoD：ObtainabilityValidator(化神)零孤儿+无 PLACEHOLDER；MonsterCurveProbe(化神)绿；BalanceProbe 绿；全量 mvn test 绿；前端 typecheck+契约绿；实跑迁移。
- 附"化神 vs 元婴"对照表。

---

---

## 执行进度（2026-06-15）

**已完成并验证（V127–V131，feature/endgame-phase0 分支）：**
- ✅ Task1 V127：化神大洲 + 4 节点（3 探幽+1 市集枢纽）+ 资源/遭遇标签 + 3 探幽签名事件 + 4 材料 + GATHER 采集闭环 + 接入路线。DelveEventCoverageTest 绿。
- ✅ Task2 V128：10 化神技能（元素×类型矩阵）+ skill_effect + 玉简配置键；玉简+四类来源由 SkillManualProvisioningService 启动自动生成。
- ✅ Task3 V129：化神装备整套 4 槽位 + effect_rule 四维 + 强化/修理材料键 + 宗门商店入边。
- ✅ Task4+5 V130：化神丹药 3 + effect_rule + 5 配方 + **化神破境丹激活（配方用元婴可达料，status 转 ACTIVE）**。
- ✅ Task6 V131：化神怪物 7 只（g37-45，四维=canonical×role_coeff，MonsterCurveProbe 绿）+ npc_skill + 节点遭遇。
- ✅ 校验：ObtainabilityValidator(化神零孤儿、无 PLACEHOLDER 残留)、MonsterCurveProbe、BalanceProbe、DelveEventCoverageTest、全量 mvn test 847/0/0 绿。

**本期暂未涉及（显式标注，后续补，§2.8 矩阵）：** 化神世界Boss、化神秘境(difficulty_grade)、组队周本、灵宠、成就(target_realm)/称号(min_realm)、坊市/拍卖扩展。框架字段已在 Phase 0 就绪，可纯数据补。

## 化神 vs 元婴 对照表（DoD 平衡产物）
| 维度 | 元婴 | 化神 | 梯度 |
|---|---|---|---|
| 怪物顶层四维(g) | g36 hp400/atk74/def55 | g45 hp480/atk90/def68 | hp ×1.20（线性） |
| 狩猎基础 exp/stone | 600/450 | 1200/900 | ×2.0 |
| 突破 exp(9层) | 43200 | 54000 | ×1.25 |
| 突破灵石(9层) | 1800 | 2250 | ×1.25 |
| 装备主属性(武器ATK) | 28 | 46 | ×1.64（tier 战力梯度） |
| 装备槽位 | 4 | 4 | — |
| 破境丹 | 元婴为旧顶境界 | 化神破境丹(元婴可达料炼制) | 突破链激活 |

## DoD（对应纵切模板 §5 + §2.8/§2.9 矩阵）
- [ ] 五维内容（技能/装备/丹药/材料/地图/资源）+ 怪物 + 获取来源就位。
- [ ] ObtainabilityValidator(化神) 零孤儿、无 PLACEHOLDER 残留（突破丹 ACTIVE）。
- [ ] MonsterCurveProbe(化神) 绿（四维落 canonical×role_coeff 容差）。
- [ ] BalanceProbe 绿 + 化神vs元婴对照表。
- [ ] 全量 mvn test 绿（含 RealmRegressionTest 1-4 境不变）；前端 typecheck/契约绿。
- [ ] @SpringBootTest 实跑 Flyway 到最新 + 启动；探针确认化神数据可读、可获取路径成立。
- [ ] 零新增 switch(realm)/硬编码。
- [ ] 攻略同步；迁移可独立回滚（enabled 下线）。
