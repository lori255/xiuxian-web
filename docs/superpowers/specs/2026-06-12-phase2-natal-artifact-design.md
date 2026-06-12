# 二期详细设计:本命法宝与概率锻造

日期:2026-06-12
前置依赖:快赢包 D 节(辅料物品与周上限);不依赖一期引擎,可与一期并行
上游文档:《玩法扩展总体规划》

## 目标

为五条修行路线各提供一件专属"本命法宝":独立本命槽、概率锻造升阶(全游戏首个启用失败概率的养成线)、高阶解锁路线专属本命技能。它是全规划的总进度线与最大灵石回收器,目标成型周期 8~12 周。

## 法宝定义

| 路线 | 法宝 | 加成倾向(每阶固定值) |
|---|---|---|
| SWORD 剑修 | 本命剑·青锋 | 攻击+4、气血+6 |
| BODY 体修 | 金身舍利 | 气血+14、防御+2 |
| ALCHEMY 丹修 | 本命丹炉·九转 | 灵力+8、气血+8 |
| SPELL 法修 | 本命法印·五行 | 灵力+10、攻击+3 |
| ARTIFACT 器修 | 本命阵盘·周天 | 防御+4、攻击+2、灵力+4 |

里程碑百分比(法宝区别于装备的稀缺百分比来源,与灵根百分比同通道叠加):4 阶 +2% 全属性、7 阶 +3%(累计 5%)、10 阶 +5%(累计 10%)。

数值校验:10 阶固定值约等于 1.5~2 件满强化装备,加上 10% 全属性,法宝满阶约提升中期玩家战力 12%~18%——显著但不碾压境界差(境界在战力公式中权重 realmIndex×180)。

## 数据模型

```sql
CREATE TABLE natal_artifact_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(64) NOT NULL UNIQUE,          -- NATAL_SWORD 等 5 条
  name VARCHAR(64) NOT NULL,
  path_code VARCHAR(32) NOT NULL UNIQUE,     -- 与路线一一对应
  description VARCHAR(255) NOT NULL,
  per_stage_bonus_json JSON NOT NULL,        -- 每阶固定值,如 {"attack":4,"hp":6}
  milestone_percent_json JSON NOT NULL,      -- {"4":2,"7":3,"10":5}
  stage_skill_json JSON NOT NULL,            -- [{"stage":7,"skillCode":"NATAL_SWORD_SKILL"},{"stage":10,"skillLevelTo":3}]
  preferred_aux_json JSON NOT NULL,          -- 偏好灵纹,如 ["METAL_PATTERN","FIRE_PATTERN"]
  enabled TINYINT NOT NULL DEFAULT 1
);

CREATE TABLE player_natal_artifact (
  player_id BIGINT PRIMARY KEY,
  artifact_code VARCHAR(64) NOT NULL,
  stage INT NOT NULL DEFAULT 0,              -- 0=法宝胚已认主未成形,1~10
  fail_streak INT NOT NULL DEFAULT 0,        -- 连续失败计数(保底)
  dormant TINYINT NOT NULL DEFAULT 0,        -- 换路线后休眠
  forged_at DATETIME, updated_at DATETIME
);

CREATE TABLE natal_forge_stage_rule (       -- 后台可调的锻造数值表
  stage INT PRIMARY KEY,                     -- 目标阶 1~10
  success_percent INT NOT NULL,
  main_material_count INT NOT NULL,
  aux_material_count INT NOT NULL,
  spirit_stone_cost INT NOT NULL,
  fail_refund_half TINYINT NOT NULL DEFAULT 0   -- 失败返还半数主材与半数灵石
);

CREATE TABLE natal_forge_log (              -- 锻造流水(审计与手感回溯)
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  player_id BIGINT NOT NULL, target_stage INT NOT NULL,
  success TINYINT NOT NULL, pity_triggered TINYINT NOT NULL,
  created_at DATETIME, INDEX idx_player (player_id)
);
```

## 锻造数值(定稿,入 natal_forge_stage_rule)

| 目标阶 | 成功率 | 主材 | 辅料 | 灵石 | 失败返还(半数主材+半数灵石) |
|---|---|---|---|---|---|
| 1/2/3 | 100% | 1/2/3 | 2/3/5 | 200/400/600 | — |
| 4/5/6 | 80%/70%/60% | 4/5/6 | 6/8/9 | 1000/1400/1800 | 否 |
| 7/8/9 | 50%/40%/30% | 7/8/9 | 11/12/14 | 2400/3000/3600 | 是 |
| 10 | 20% | 12 | 18 | 5000 | 是 |

- **保底**:`fail_streak ≥ 2` 时本次必成(锻造界面实时显示"连续失败 X/2,下次必成"——保底可见是体验关键);成功后清零。
- **失败不掉阶**,任何情况下不破坏法宝。
- 辅料须为该法宝的偏好灵纹(每路线 2 种);非偏好灵纹通过炼器副业新配方"转纹"按 2:1 兑换(给器修/炼器副业新出口)。
- 期望成型周期核算(含失败损耗与保底):全程期望消耗主材约 84(基础 57)、辅料约 160、灵石约 2.9 万(基础 1.94 万)。主材周入 6~8(三期周本)、辅料周上限 20,顺利约 8 周、平均约 12 周成型;灵石周耗约 2000~2800,为中期玩家周收入的 35%~55%。失败时辅料不返还(仅 7 阶起返还半数主材与半数灵石)。

## 获取与认主

- **法宝胚(NATAL_EMBRYO)**:三期周本上线前,临时来源 = 世界 Boss 贡献档"主力"及以上首次达成赠送(每角色一次);三期上线后切换为周本首通保底掉落,世界 Boss 来源关闭(配置开关 `natal.embryo_source=WORLD_BOSS|RAID`)。
- **认主**:需修行路线等级 ≥ 6;消耗法宝胚,按当前路线生成对应法宝(stage=0,即给出每阶固定值的 50% 作为"胚体加成",让认主当场有感)。
- **阶数上限 = 路线等级 ÷ 3**(向下取整):10 阶需路线 30 级,把路线升级纳入法宝进度线。

## 换路线规则

玩家更换修行路线后,本命法宝进入休眠(`dormant=1`,加成与技能全部失效);切回原路线自动唤醒。可执行**重铸本源**:消耗 5000 灵石 + 10 主材,将法宝转为新路线对应法宝,阶数 = 原阶数 × 70%(向下取整),`fail_streak` 清零。同一时间仅有一件本命法宝。

## 属性与技能接入

- `PlayerService.effectiveStats()` 聚合处新增 `totalNatalArtifactEffect(playerId)`(与称号/路线加成同模式);里程碑百分比并入百分比通道(与灵根百分比相加)。`dormant=1` 时返回空效果。
- 本命技能:新增 5 条主动技能(skill 表,`source=NATAL` 标记,不可在功法页学习/遗忘),7 阶自动习得并占用独立"本命技能位"(不占 `player.max_equipped_skills=4`);10 阶技能等级提升至 3。技能效果用现有 `skill_effect` 框架:
  - 剑修·本命剑诀:高倍率单体 + 自身攻击短暂提升;
  - 体修·金身震慑:护盾 + 嘲讽向减伤(STAT_REDUCE 敌攻);
  - 丹修·丹火护心:我方单体大额治疗 + HOT(一期后 target_scope=SINGLE_ALLY 生效,一期未上线时降级为 SELF);
  - 法修·五行轮转:中倍率伤害 + 按自身灵根元素附加克制;
  - 器修·阵盘困缚:伤害 + 定身(ROOT)概率。
  具体倍率在实施时按现有同境界技能的 1.2~1.4 倍设定并走平衡回归。

## API 与前端

- `GET /api/natal-artifact`(当前法宝/阶数/保底进度/下一阶消耗)、`POST /api/natal-artifact/awaken`(认主)、`POST /api/natal-artifact/forge`、`POST /api/natal-artifact/reforge`(重铸本源);
- 锻造接口加分布式锁(与现有物品使用锁同模式)防连点重复消耗;
- 前端:角色页新增"本命"卡片(法宝立绘文案、阶数、星级条);锻造页展示成功率/保底进度/材料缺口,并联动坊市求购入口(缺纹直接跳转求购)。

## 成就与纪事

新增成就:初次认主、淬至 4/7/10 阶(各路线通用计数)、"全服首位 10 阶"(唯一性成就,奖励限定称号"器成天命",称号属性走 title 框架:全属性 +1%);7 阶及以上锻造成功写入世界纪事(欧非话题来源)。

## 配置项(game_config)

`natal.unlock_path_level=6`、`natal.stage_per_path_level=3`、`natal.pity_threshold=2`、`natal.embryo_source=WORLD_BOSS`、`natal.reforge_stone_cost=5000`、`natal.reforge_keep_percent=70`。锻造阶数值走 `natal_forge_stage_rule` 表,两者均接入 GM 后台。

## 实施步骤

1. 表结构与模板数据(5 法宝 + 阶规则表)+ 主材/法宝胚物品建档;
2. 认主/锻造/保底/重铸服务与并发锁、锻造流水;
3. effectiveStats 接入 + 百分比通道合并;
4. 本命技能 5 条与习得逻辑(一期未上线时治疗技降级 SELF);
5. 世界 Boss 法宝胚临时来源 + 配置开关;
6. 转纹配方(炼器副业)+ 坊市联动;
7. 成就/称号/纪事;前端本命卡片与锻造页;
8. 实跑迁移与应用验证;player_guide 新增"本命法宝"章节;经济观测(锻造流水周报)。

## 验收标准

- 五条路线认主/锻造/保底/失败返还/上限约束全部按表执行,锻造流水可查;
- 换路线休眠与重铸正确;effectiveStats 与战力评分变化与配置一致;
- 7 阶技能自动习得且不占功法位;辅料消耗计入偏好灵纹校验;
- GM 后台可调全部数值;player_guide 已更新。

## 工作量估计

后端约 8~10 人日,前端约 4~5 人日;无引擎级风险,主要回归点为 effectiveStats 聚合与战力评分。
