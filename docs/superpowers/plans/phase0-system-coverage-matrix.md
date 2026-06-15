# Phase 0 产物 · 系统覆盖矩阵 + 灵石流量表 + ID 段分配表

日期：2026-06-15　父：`2026-06-15-endgame-expansion-roadmap.md` §12.1/§12.2/§12.4
状态：Phase 0 定稿，供 Phase 1–6 每个境界纵切逐项核对。

---

## 1. 系统覆盖矩阵（每期纵切照此核对，逐项交付或显式标注"本期不涉及"）

| 系统 | 每境界都补? | Phase 0 状态 | 备注 / 已加字段 |
|---|---|---|---|
| 技能 skill/skill_effect/玉简来源 | 是 | 框架就绪 | skill.manual.*.<REALM> 键由纵切补（SkillManualProvisioningService 已数据驱动） |
| 装备(槽位×品阶)/丹药/材料 item_template | 是 | 框架就绪 | realm_required 已有；tier 战力比 equipment.tier_ratio=1.9 |
| 副业配方 recipe_template/recipe_input/recipe_output | 是 | 框架就绪 | 输入材料须本境界可达(§12.3)；recipe 用独立输入/输出表（非 JSON） |
| 资源 drop_rule(GATHER/通道)+标签 | 是 | 框架就绪 | 新材料周上限 material.weekly_<REALM>_cap=20 已建 |
| 怪物 npc_template + decision_tree_json | 是 | 框架就绪 | 四维手写死值 → MonsterCurveProbe 反向校验(canonical×role_coeff) |
| 世界Boss world_boss_template.realm | 是 | 框架就绪 | realmLabel 已数据驱动；数量/难度梯度由纵切定 |
| 秘境 secret_realm_template.min_realm | 是 | **已加 difficulty_grade(LOW/MID/HIGH)** | 入场=该境界1层，按难度分档奖励梯度 |
| 组队周本 raid_template.min_realm | 是 | **已交付(V154)** | 6境界各1周本(3阶段SMALL_BOSS×2+FINAL_BOSS复用本境界怪+掉落池) |
| 灵宠 pet_template | 是 | **已交付(V154)** | 6境界各1灵宠(realm_required+本境界技能池+捕获源秘境Boss/周本) |
| 本命法宝 natal 阶数/胚来源 | 是 | realm_template.natal_max_stage 已就绪(新6境=10) | 胚来源渠道由纵切补 |
| 宗门商店 sect_shop_item | 是 | sect_level_required 已有(现映射1/3/5/7) | 宗门等级上限决策见 §4；新境界门槛映射由纵切定 |
| 坊市/商人 merchant / 拍卖 auction_pool_item.min_realm | 是 | min_realm 已有 | 商人是否按 min_realm 开放：纵切决策 |
| 成就 achievement / 称号 title | 是 | **已加 achievement_template.target_realm / title_template.min_realm** | 按境界派发 |
| 排行榜 ranking | 框架+每期初值 | 境界榜已数据驱动序号 | 战力分段是否按境界段位：见 §4（暂不分段） |
| 每日任务/长期派遣 | 是 | 推荐须数据驱动(按 realm_required) | 勿硬编码 case |
| 地图连通 map_route/teleport | 是 | 规范见 §4 | 新大洲经枢纽/支线/传送挂载既有世界 |
| 探幽 archetype+签名事件 | 是 | DelveEventCoverageTest 已数据驱动 | 每 delve 节点 ≥1 enabled 事件 |
| 前端 format.ts realmLabels/realmOrder/攻略 | 是 | **已补 6 境界+去重单一源+攻略骨架** | — |
| 突破链/文案/成功率 | 框架 | **已数据驱动(0g)+占位料(0a)** | 纵切补真实突破料并转 status=ACTIVE |

---

## 2. 灵石流量表（0e；经济护栏基线）

**faucet（产出）相邻境界 ×2.0**（与 hunt_base 同步，BalanceProbe 区间 [1.9,2.3]）：

| 境界 | hunt_base_exp | hunt_base_stone | 相邻 stone 比 |
|---|---|---|---|
| 元婴 | 600 | 450 | — |
| 化神 | 1200 | 900 | 2.0 |
| 炼虚 | 2400 | 1800 | 2.0 |
| 合体 | 4800 | 3600 | 2.0 |
| 大乘 | 9600 | 7200 | 2.0 |
| 渡劫 | 19200 | 14400 | 2.0 |
| 飞升 | 38400 | 28800 | 2.0 |

**sink（消耗）须同步抬升**以防净产出冲垮老经济：
- 突破灵石 = `50×层×(序号+1)`（公式已含序号，自动随境界涨）。
- 装备强化/修理消耗、坊市手续费、宗门贡献涨价：由各纵切按本境界 tier 物价定（材料只吃本境界 tier，不跨级 fallback）。
- 新材料周上限 `material.weekly_<REALM>_cap`（默认 20）防农民失控。

**目标**：相邻境界 faucet 比与 sink 比同落 [1.9,2.3]，净产出梯度受控（BalanceProbe 经济断言 + 上线后监控小时产出）。

---

## 3. ID 段分配表（0a；执行前 `grep 'INSERT INTO <表>'` 复核现有最大值）

现状基线：item `6001-6xxx` + 玉简 `100000+skill_id`；skill `11001-11108`；npc `3001-12002`；world_boss `12001+`；secret_realm `9301-9308`；map_node `16001+`。占位突破丹已用各 item 段首位（60001/61001/…/65001）。

| 表 | 段宽 | 化神(4) | 炼虚(5) | 合体(6) | 大乘(7) | 渡劫(8) | 飞升(9) |
|---|---|---|---|---|---|---|---|
| skill | 1000 | 24000–24999 | 25000– | 26000– | 27000– | 28000– | 29000–29999 |
| item_template | 2000 | 64000–65999 | 66000– | 68000– | 70000– | 72000– | 74000–75999 |
| npc_template | 1000 | 34000–34999 | 35000– | 36000– | 37000– | 38000– | 39000–39999 |
| world_boss_template | 100 | 13400– | 13500– | 13600– | 13700– | 13800– | 13900– |
| secret_realm_template | 100 | 9400– | 9500– | 9600– | 9700– | 9800– | 9900– |
| raid_template | 100 | 10400– | 10500– | 10600– | 10700– | 10800– | 10900– |
| pet_template | 100 | 14400– | 14500– | 14600– | 14700– | 14800– | 14900– |
| map_region/node | 1000 | 17400– | … | … | … | … | 17900– |
| recipe_template | 1000 | 84000– | … | … | … | … | 89000– |

> 占位突破丹占各 item 段首位（如化神 60001），纵切真实物品从段内其它号起。玉简 item=100000+skill_id（24000–29999→124000–129999），与 64000–75999 不冲突。
>
> **⚠️ 踩坑（2026-06-15 化神 Task1）**：V125 占位破境丹用了 `60001/61001/62001/63001/64001/65001`（每境界 item 段的 X0001）。化神 item 段 64000–65999 内 **64001(渡劫占位丹)/65001(飞升占位丹) 已被占用**——纵切材料/装备/丹药须避开这两个 ID（化神实际从 64011 起）。ON DUPLICATE KEY UPDATE 撞 PK 会改既有行的部分列（未列入 UPDATE 的 code 不变）造成"行错乱+code 未建成"，且**污染被撞行**。各纵切定 ID 前先 `SELECT id,code FROM item_template WHERE id BETWEEN <seg_lo> AND <seg_hi>` 核实空位。

---

## 4. 待决策（§12.6/§13；Phase 0 暂定结论，对应期可改）

- **排行榜战力分段**：暂**不按境界分段**（保持全服统一战力/境界榜）；塔/榜赛季字段 Phase 0 评估结论=暂不加列，走 game_config 命名空间即可，Phase 6 飞升若需赛季再补（§13.4）。
- **宗门等级上限**：现 `sect.max_level=10`，玉简映射用到 7；新境界宗门商店门槛在 1–10 内分配，**暂不扩上限**。
- **商人按 min_realm 开放**：纵切决策（默认沿用现有不按境界硬锁）。
- **渡劫真天劫机制**：Phase 5 前定；若做真天劫为从 0 起的新系统，单独立子计划（§13.3）。
- **飞升顶点循环**：Phase 6 DoD 必含（至少 §13.4 选项 A：无尽塔赛季排行结算 + 飞升专属 Boss/秘境高难档）。
- **老玩家过渡(0j)**：`progression.catchup.*` / `progression.overflow_exp.compensate` 已建默认保守（关闭），上线策略对应期定。
