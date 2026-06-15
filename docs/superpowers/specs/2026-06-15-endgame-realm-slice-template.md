# 境界纵切 · 通用计划模板（Phase 1 实例：化神）

日期：2026-06-15
状态：规划中（待评审）
父文档：`2026-06-15-endgame-expansion-roadmap.md`；前置：Phase 0 完成。

> **使用方式**：本文件是"一个境界一期"的可复用模板，下文以 **化神（序号4，g=37..45）** 为首个实例。炼虚/合体/大乘/渡劫/飞升（Phase 2–6）各复制一份本结构的实例文档，**只改境界名与数据/数值，结构与校验不变**。
>
> **护栏复述（强制，父文档 §2）**：① 平衡——本期所有数值落在 Phase 0 曲线上，附对照表，BalanceProbe 绿；② 可扩展——全数据落地，零 `switch(realm)`/硬编码，遇坏代码先重构再写；③ 完整——本期每样新增可拥有物经 ObtainabilityValidator 全绿，获取闭环+使用出口齐套。

## 0. 本期目标（化神）
为化神境界补齐五维内容 + 怪物 + 获取闭环，使玩家从元婴突破化神后有完整可玩、平衡的内容，并能继续向炼虚推进。

## 1. 前置确认
- Phase 0 已完成：化神在 `realm_template`（序号4）、突破链 元婴→化神、曲线值已定、两个校验器可用。
- 读真实库确认化神的 `stat_multiplier/min_exp/hunt_base_*` 与 Phase 0 对照表一致。

## 2. 内容生产（按 DoD §5 六维 + 配套；全部数据驱动）

### 2.1 怪物（npc_template g=37..45）
- 小怪/精英/守关/（可选世界Boss）若干，属性由 `MonsterThreatScaling`/Phase0 曲线在 g=37..45 生成校准；`npc_skill` 配本境界技能使其会用。
- 校验：BalanceProbe 化神怪物威胁落曲线；与玩家化神功率对位（不碾压/不送)。

### 2.2 地图（新大洲/地界，min_realm=化神）
- `map_region`(min_realm=化神) + 若干 `map_node`，含 `map_node_resource_tag`/`map_node_encounter_tag`/`map_node_npc_encounter`、探幽 `archetype_code`；与既有世界经 `map_route`/传送连通。
- 每个 delve 节点须有签名复杂事件（既有硬约束，见 DelveEventCoverageTest）。

### 2.3 技能（化神技能集）
- 元素×类型矩阵延续 V56 风格（金木水火土雷风冰混元 × 攻/防/控/被动/辅），`skill`(realm_required=化神)+`skill_effect` 齐全、词条可生效；学习 exp/灵石落曲线。

### 2.4 物品（装备/丹药/材料）
- 装备：化神各槽位整套（`item_template` realm_required=化神，含强化/修理材料映射 `equipment.*.<化神>`）。
- 丹药：疗伤/回灵/修为/突破（元婴→化神突破丹）等；按品阶分档。
- 材料：化神新材料（炼丹/炼器/制符/突破输入）。

### 2.5 副业（配方）
- `recipe_template`+`recipe_input/output` 覆盖：用化神材料炼化神丹药/装备/符；**配方输入材料本身必须可达**（见 2.6）。

### 2.6 资源（新材料获取闭环）
- 化神材料的采集/掉落/探幽产出：`drop_rule`(MAP_NODE,GATHER / 对应通道) + 资源标签，挂在 2.2 的化神地图节点。

### 2.7 获取来源齐套（可获取闭环的来源侧）
- 技能玉简：`skill_manual` + 四类来源（掉落/宗门商店/坊市/世界节点），按 `skill.manual.*.<化神>`（Phase 0/二期已建键，填化神值）。
- 装备/丹药/材料：掉落(`drop_rule`)/`sect_shop_item`/`merchant_offer_template`/秘境/突破奖励按 `<domain>.*.<化神>` 配齐。

## 3. 平衡校验（产物）
- 附"化神 vs 元婴"对照表：玩家功率、典型怪 HP/攻/防、突破 exp、代表性掉落价值，梯度落 Phase 0 目标区间。
- BalanceProbe 对化神全绿。

## 4. 完整性校验（产物）
- ObtainabilityValidator 过滤 realm_required=化神：本期每个新增 item/skill ≥1 条可达入边、前置递归可达、有使用出口；孤儿清单为空。

## 5. 验证清单（本期 DoD，对应父文档 §5）
- [ ] 五维内容 + 怪物 + 获取来源全部就位（逐项核对 §2 清单）。
- [ ] ObtainabilityValidator(化神) 全绿，零孤儿。
- [ ] BalanceProbe(化神) 全绿 + 对照表附上。
- [ ] 全量 `mvn test` 绿（含 1–4 境界回归不变）；前端 typecheck/契约绿。
- [ ] `@SpringBootTest` 实跑 Flyway 到最新 + 启动；探针确认化神数据落库可读、可获取路径成立。
- [ ] 前端 `format.ts` 化神名 + 攻略页化神章节填充。
- [ ] 零新增 `switch(realm)`/硬编码；途中如遇坏代码，先重构提交再继续。
- [ ] 迁移可独立回滚；化神可经 `realm_template.enabled` 下线。

## 6. 提交切分（建议）
1. 迁移：化神 怪/图/技能/物品/副业/资源 数据（可按维度多个迁移）。
2. 必要的服务侧适配（应为零或极少；若需写 `switch`/硬编码→先重构）。
3. 校验器跑绿 + 对照表 + 攻略同步。
每步独立提交、说明。

---
### Phase 2–6 实例（待 Phase 1 验证套路跑通后各自产文档）
炼虚(序号5,g46-54) / 合体(6,55-63) / 大乘(7,64-72) / 渡劫(8,73-81) / 飞升(9,82-90)。
各复用本模板，数据/数值按 Phase 0 曲线对应段位填写；飞升为顶境界，额外收尾"封顶体验"（成就/探幽榜/塔顶等）。
