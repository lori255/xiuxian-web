# 功法与技能扩展设计：100+ 技能池

目标：把现有 19 个技能扩展为可长期运营的 100+ 技能池，并覆盖当前项目实际使用的境界、元素与类型路线。

## 设计边界

- 当前有效境界按现有玩法与前端使用：`QI_REFINING`、`FOUNDATION`、`GOLDEN_CORE`、`NASCHANT_SOUL`。
- 当前玩家技能元素使用：`METAL`、`WOOD`、`WATER`、`FIRE`、`EARTH`、`THUNDER`、`WIND`、`ICE`、`MIXED`。
- `BEAST` 保留给 NPC，不进入玩家可学功法。
- 战斗与被动效果统一由 `skill_effect` 表驱动：
  - 主动效果支持 `DAMAGE`、`HEAL`、`SHIELD`、`CONTROL`、`DOT`、`HOT`、`STAT_REDUCE`、`MP_RESTORE`、`SHIELD_BREAK`。
  - 被动效果使用 `PASSIVE + STAT_BONUS` 行，支持气血、灵力、攻击、防御、修炼效率、突破率、探索风险。
  - 敌方效果会吃境界/层级差距压制；低境界打高境界时，伤害、持续伤害、削弱、破盾等数值降低，控制概率与持续回合也会受影响。
  - `passive_effect_json` 仅作为迁移输入，迁移后删除；后续新增技能不得再写被动 JSON。

落地前置项：

- 统一 `NASCHANT_SOUL` / `NASCENT_SOUL` 命名。现有大量地图、怪物、前端枚举使用 `NASCHANT_SOUL`，而 `realm_template` 里是 `NASCENT_SOUL`。
- 前端 `formatSkillPath` 需要补 `MIND`、`MIXED`，否则部分路线会显示未知。
- 控制技能已附加 1 回合眩晕；数值上按“低伤害 + 控制机会”平衡，不再与同境界纯输出技能同伤害。
- 护盾技能由结构化 `SHIELD` 效果提供护盾值，默认按等级成长，不再只靠持续回合区分。

## 平衡规则

主动技能的核心收益按当前 `SkillGrowth.activeValue` 计算，每级约 +12%。因此基础值不能随境界膨胀过猛，否则 10 级后会压坏怪物血量。

| 境界 | 攻击基础值 | 控制基础值 | 治疗基础值 | 灵力消耗 | 冷却 |
|---|---:|---:|---:|---:|---:|
| 练气 | 34-54 | 36-44 | 24-30 | 8-22 | 1-3 |
| 筑基 | 66-96 | 68-80 | 50-60 | 22-42 | 2-3 |
| 金丹 | 108-154 | 110-128 | 84-100 | 42-68 | 2-4 |
| 元婴 | 170-230 | 168-190 | 128-150 | 72-108 | 3-4 |

学习与升级消耗建议用公式生成，避免 108 条手填后难维护：

```text
learnExp = realmBase * typeMultiplier
learnSpiritStone = round(learnExp / 4)
upgradeExpBase = learnExp * realmUpgradeRatio
upgradeSpiritStoneBase = learnSpiritStone * realmUpgradeRatio

realmBase:
QI_REFINING=180, FOUNDATION=420, GOLDEN_CORE=820, NASCHANT_SOUL=1500

typeMultiplier:
ATTACK=1.00, CONTROL=1.05, DEFENSE=0.90, SUPPORT=0.95, PASSIVE=1.15

realmUpgradeRatio:
QI_REFINING=0.60, FOUNDATION=0.45, GOLDEN_CORE=0.35, NASCHANT_SOUL=0.30
```

## 108 门技能设计

表内 `dmg` 对 `SUPPORT` 为治疗值的负数；`DEFENSE` 仍为 0；`PASSIVE` 的数值为每级加成。

| # | 境界 | 元素 | code | 名称 | type/path | dmg | mp | cd | passive |
|---:|---|---|---|---|---|---:|---:|---:|---|
| 1 | QI_REFINING | METAL | QI_METAL_EDGE | 凝金剑诀 | ATTACK/COMBAT | 36 | 9 | 1 | {} |
| 2 | QI_REFINING | METAL | QI_METAL_WARD | 金鳞护气 | DEFENSE/DEFENSE | 0 | 11 | 2 | {} |
| 3 | QI_REFINING | METAL | QI_METAL_BONE | 金骨入门诀 | PASSIVE/BODY | 0 | 0 | 0 | {"attack":1,"defense":1} |
| 4 | QI_REFINING | WOOD | QI_WOOD_THORN | 青藤刺 | ATTACK/COMBAT | 34 | 8 | 1 | {} |
| 5 | QI_REFINING | WOOD | QI_WOOD_RENEW | 小青回息 | SUPPORT/HEAL | -26 | 12 | 3 | {} |
| 6 | QI_REFINING | WOOD | QI_WOOD_BREATH | 草木吐纳篇 | PASSIVE/TUNA | 0 | 0 | 0 | {"cultivationRatePercent":3,"mp":4} |
| 7 | QI_REFINING | WATER | QI_WATER_NEEDLE | 清水针 | ATTACK/COMBAT | 35 | 9 | 1 | {} |
| 8 | QI_REFINING | WATER | QI_WATER_MEND | 润脉术 | SUPPORT/HEAL | -30 | 14 | 3 | {} |
| 9 | QI_REFINING | WATER | QI_WATER_MIND | 静水守心诀 | PASSIVE/MIND | 0 | 0 | 0 | {"mp":6,"defense":1} |
| 10 | QI_REFINING | FIRE | QI_FIRE_SPARK | 赤焰弹 | ATTACK/COMBAT | 48 | 17 | 2 | {} |
| 11 | QI_REFINING | FIRE | QI_FIRE_SMOKE | 烟火迷身 | CONTROL/COMBAT | 40 | 15 | 2 | {} |
| 12 | QI_REFINING | FIRE | QI_FIRE_HEART | 火心诀 | PASSIVE/COMBAT | 0 | 0 | 0 | {"attack":1,"mp":4} |
| 13 | QI_REFINING | EARTH | QI_EARTH_STRIKE | 坠石击 | ATTACK/COMBAT | 42 | 13 | 2 | {} |
| 14 | QI_REFINING | EARTH | QI_EARTH_WALL | 土墙护身 | DEFENSE/DEFENSE | 0 | 10 | 2 | {} |
| 15 | QI_REFINING | EARTH | QI_EARTH_BODY | 厚土锻体篇 | PASSIVE/BODY | 0 | 0 | 0 | {"hp":10,"defense":1} |
| 16 | QI_REFINING | THUNDER | QI_THUNDER_PALM | 引雷掌 | ATTACK/COMBAT | 54 | 22 | 3 | {} |
| 17 | QI_REFINING | THUNDER | QI_THUNDER_FLASH | 惊雷定步 | CONTROL/COMBAT | 44 | 18 | 2 | {} |
| 18 | QI_REFINING | THUNDER | QI_THUNDER_NERVE | 雷息淬脉诀 | PASSIVE/MIND | 0 | 0 | 0 | {"attack":1,"mp":5} |
| 19 | QI_REFINING | WIND | QI_WIND_BLADE | 轻风刃 | ATTACK/COMBAT | 44 | 15 | 2 | {} |
| 20 | QI_REFINING | WIND | QI_WIND_SNARE | 回风缚影 | CONTROL/COMBAT | 36 | 12 | 1 | {} |
| 21 | QI_REFINING | WIND | QI_WIND_STEP | 风行小周天 | PASSIVE/TUNA | 0 | 0 | 0 | {"attack":1,"cultivationRatePercent":2} |
| 22 | QI_REFINING | ICE | QI_ICE_SPIKE | 霜刺 | ATTACK/COMBAT | 40 | 14 | 2 | {} |
| 23 | QI_REFINING | ICE | QI_ICE_SKIN | 薄霜护体 | DEFENSE/DEFENSE | 0 | 12 | 2 | {} |
| 24 | QI_REFINING | ICE | QI_ICE_MIND | 冰心初篇 | PASSIVE/MIND | 0 | 0 | 0 | {"mp":5,"defense":1} |
| 25 | QI_REFINING | MIXED | QI_MIXED_RIPPLE | 混元波 | ATTACK/COMBAT | 46 | 18 | 2 | {} |
| 26 | QI_REFINING | MIXED | QI_MIXED_SETTLE | 调元术 | SUPPORT/HEAL | -24 | 10 | 2 | {} |
| 27 | QI_REFINING | MIXED | QI_MIXED_CYCLE | 小混元周天 | PASSIVE/TUNA | 0 | 0 | 0 | {"hp":6,"mp":6,"cultivationRatePercent":2} |
| 28 | FOUNDATION | METAL | FD_METAL_RAIN | 剑雨诀 | ATTACK/COMBAT | 70 | 24 | 2 | {} |
| 29 | FOUNDATION | METAL | FD_METAL_BARRIER | 金甲成罡 | DEFENSE/DEFENSE | 0 | 24 | 3 | {} |
| 30 | FOUNDATION | METAL | FD_METAL_BODY | 剑骨筑基篇 | PASSIVE/BODY | 0 | 0 | 0 | {"attack":2,"defense":2} |
| 31 | FOUNDATION | WOOD | FD_WOOD_SPEAR | 木灵枪 | ATTACK/COMBAT | 66 | 22 | 2 | {} |
| 32 | FOUNDATION | WOOD | FD_WOOD_REGEN | 续脉青华术 | SUPPORT/HEAL | -54 | 28 | 3 | {} |
| 33 | FOUNDATION | WOOD | FD_WOOD_ROOT | 青华根息诀 | PASSIVE/TUNA | 0 | 0 | 0 | {"cultivationRatePercent":4,"mp":10} |
| 34 | FOUNDATION | WATER | FD_WATER_STREAM | 分流剑 | ATTACK/COMBAT | 68 | 23 | 2 | {} |
| 35 | FOUNDATION | WATER | FD_WATER_REVIVE | 活水回元 | SUPPORT/HEAL | -60 | 30 | 3 | {} |
| 36 | FOUNDATION | WATER | FD_WATER_SOUL | 水府凝神篇 | PASSIVE/MIND | 0 | 0 | 0 | {"mp":12,"defense":2} |
| 37 | FOUNDATION | FIRE | FD_FIRE_BLADE | 玄火刃 | ATTACK/COMBAT | 86 | 34 | 3 | {} |
| 38 | FOUNDATION | FIRE | FD_FIRE_BLIND | 烈烟遮目 | CONTROL/COMBAT | 72 | 30 | 2 | {} |
| 39 | FOUNDATION | FIRE | FD_FIRE_CORE | 炎基诀 | PASSIVE/COMBAT | 0 | 0 | 0 | {"attack":2,"mp":8} |
| 40 | FOUNDATION | EARTH | FD_EARTH_HAMMER | 碎岩锤 | ATTACK/COMBAT | 76 | 27 | 2 | {} |
| 41 | FOUNDATION | EARTH | FD_EARTH_BASTION | 岩垒护身 | DEFENSE/DEFENSE | 0 | 25 | 2 | {} |
| 42 | FOUNDATION | EARTH | FD_EARTH_MERIDIAN | 山脉锻体篇 | PASSIVE/BODY | 0 | 0 | 0 | {"hp":18,"defense":2} |
| 43 | FOUNDATION | THUNDER | FD_THUNDER_ARC | 雷弧斩 | ATTACK/COMBAT | 96 | 42 | 3 | {} |
| 44 | FOUNDATION | THUNDER | FD_THUNDER_STUN | 震雷锁影 | CONTROL/COMBAT | 80 | 36 | 3 | {} |
| 45 | FOUNDATION | THUNDER | FD_THUNDER_PULSE | 雷基炼脉诀 | PASSIVE/MIND | 0 | 0 | 0 | {"attack":2,"mp":12} |
| 46 | FOUNDATION | WIND | FD_WIND_CRESCENT | 罡风月刃 | ATTACK/COMBAT | 82 | 32 | 2 | {} |
| 47 | FOUNDATION | WIND | FD_WIND_BIND | 风绳缚影 | CONTROL/COMBAT | 68 | 26 | 2 | {} |
| 48 | FOUNDATION | WIND | FD_WIND_BREATH | 风息筑基篇 | PASSIVE/TUNA | 0 | 0 | 0 | {"attack":2,"cultivationRatePercent":3} |
| 49 | FOUNDATION | ICE | FD_ICE_LANCE | 玄冰枪 | ATTACK/COMBAT | 78 | 30 | 2 | {} |
| 50 | FOUNDATION | ICE | FD_ICE_ARMOR | 玄冰甲 | DEFENSE/DEFENSE | 0 | 28 | 3 | {} |
| 51 | FOUNDATION | ICE | FD_ICE_HEART | 冰魄守心篇 | PASSIVE/MIND | 0 | 0 | 0 | {"mp":12,"defense":2} |
| 52 | FOUNDATION | MIXED | FD_MIXED_WAVE | 两仪灵波 | ATTACK/COMBAT | 88 | 38 | 3 | {} |
| 53 | FOUNDATION | MIXED | FD_MIXED_HARMONY | 两仪调息 | SUPPORT/HEAL | -50 | 26 | 2 | {} |
| 54 | FOUNDATION | MIXED | FD_MIXED_ROOT | 两仪根基诀 | PASSIVE/TUNA | 0 | 0 | 0 | {"hp":12,"mp":12,"cultivationRatePercent":3} |
| 55 | GOLDEN_CORE | METAL | GC_METAL_PRESS | 丹金剑压 | ATTACK/COMBAT | 116 | 46 | 2 | {} |
| 56 | GOLDEN_CORE | METAL | GC_METAL_DOME | 丹金罩 | DEFENSE/DEFENSE | 0 | 42 | 3 | {} |
| 57 | GOLDEN_CORE | METAL | GC_METAL_SEAL | 金丹剑印 | PASSIVE/COMBAT | 0 | 0 | 0 | {"attack":3,"defense":3} |
| 58 | GOLDEN_CORE | WOOD | GC_WOOD_DRAGON | 青龙藤 | ATTACK/COMBAT | 108 | 42 | 2 | {} |
| 59 | GOLDEN_CORE | WOOD | GC_WOOD_VITAL | 万木生息 | SUPPORT/HEAL | -88 | 48 | 3 | {} |
| 60 | GOLDEN_CORE | WOOD | GC_WOOD_PILL | 丹木长生诀 | PASSIVE/TUNA | 0 | 0 | 0 | {"cultivationRatePercent":5,"mp":18} |
| 61 | GOLDEN_CORE | WATER | GC_WATER_TIDE | 丹潮斩 | ATTACK/COMBAT | 112 | 44 | 2 | {} |
| 62 | GOLDEN_CORE | WATER | GC_WATER_RETURN | 潮回归元 | SUPPORT/HEAL | -100 | 54 | 4 | {} |
| 63 | GOLDEN_CORE | WATER | GC_WATER_MIRROR | 水镜丹心诀 | PASSIVE/MIND | 0 | 0 | 0 | {"mp":22,"defense":3} |
| 64 | GOLDEN_CORE | FIRE | GC_FIRE_BURN | 丹火焚影 | ATTACK/COMBAT | 140 | 60 | 3 | {} |
| 65 | GOLDEN_CORE | FIRE | GC_FIRE_PRISON | 火牢锁身 | CONTROL/COMBAT | 118 | 52 | 3 | {} |
| 66 | GOLDEN_CORE | FIRE | GC_FIRE_SUN | 丹火真阳诀 | PASSIVE/COMBAT | 0 | 0 | 0 | {"attack":4,"mp":16} |
| 67 | GOLDEN_CORE | EARTH | GC_EARTH_PILLAR | 地脉丹柱 | ATTACK/COMBAT | 124 | 50 | 2 | {} |
| 68 | GOLDEN_CORE | EARTH | GC_EARTH_DOMAIN | 厚土丹域 | DEFENSE/DEFENSE | 0 | 46 | 3 | {} |
| 69 | GOLDEN_CORE | EARTH | GC_EARTH_MOUNTAIN | 山岳金丹诀 | PASSIVE/BODY | 0 | 0 | 0 | {"hp":30,"defense":4} |
| 70 | GOLDEN_CORE | THUNDER | GC_THUNDER_JUDGMENT | 丹雷裁影 | ATTACK/COMBAT | 154 | 68 | 4 | {} |
| 71 | GOLDEN_CORE | THUNDER | GC_THUNDER_CHAIN | 雷锁三息 | CONTROL/COMBAT | 128 | 58 | 3 | {} |
| 72 | GOLDEN_CORE | THUNDER | GC_THUNDER_CORE | 雷丹炼神诀 | PASSIVE/MIND | 0 | 0 | 0 | {"attack":4,"mp":20} |
| 73 | GOLDEN_CORE | WIND | GC_WIND_SKY | 天风切 | ATTACK/COMBAT | 132 | 56 | 3 | {} |
| 74 | GOLDEN_CORE | WIND | GC_WIND_CAGE | 风牢术 | CONTROL/COMBAT | 110 | 48 | 2 | {} |
| 75 | GOLDEN_CORE | WIND | GC_WIND_CLOUD | 云风丹息诀 | PASSIVE/TUNA | 0 | 0 | 0 | {"attack":3,"cultivationRatePercent":4} |
| 76 | GOLDEN_CORE | ICE | GC_ICE_MOON | 冰月斩 | ATTACK/COMBAT | 126 | 54 | 3 | {} |
| 77 | GOLDEN_CORE | ICE | GC_ICE_CRYSTAL | 玄晶丹甲 | DEFENSE/DEFENSE | 0 | 50 | 3 | {} |
| 78 | GOLDEN_CORE | ICE | GC_ICE_SOUL | 冰魄丹魂诀 | PASSIVE/MIND | 0 | 0 | 0 | {"mp":20,"defense":4} |
| 79 | GOLDEN_CORE | MIXED | GC_MIXED_ORBIT | 混元丹轮 | ATTACK/COMBAT | 142 | 64 | 3 | {} |
| 80 | GOLDEN_CORE | MIXED | GC_MIXED_FLOW | 丹轮回息 | SUPPORT/HEAL | -84 | 46 | 3 | {} |
| 81 | GOLDEN_CORE | MIXED | GC_MIXED_PILL | 混元丹经 | PASSIVE/TUNA | 0 | 0 | 0 | {"hp":24,"mp":24,"cultivationRatePercent":4} |
| 82 | NASCHANT_SOUL | METAL | NS_METAL_SOUL_SWORD | 元金魂剑 | ATTACK/COMBAT | 180 | 78 | 3 | {} |
| 83 | NASCHANT_SOUL | METAL | NS_METAL_SOUL_WARD | 元金神甲 | DEFENSE/DEFENSE | 0 | 70 | 3 | {} |
| 84 | NASCHANT_SOUL | METAL | NS_METAL_SOUL_SEAL | 元金魂印诀 | PASSIVE/COMBAT | 0 | 0 | 0 | {"attack":5,"defense":5} |
| 85 | NASCHANT_SOUL | WOOD | NS_WOOD_WORLD_TREE | 灵木法相 | ATTACK/COMBAT | 170 | 72 | 3 | {} |
| 86 | NASCHANT_SOUL | WOOD | NS_WOOD_SOUL_RETURN | 木灵返魂 | SUPPORT/HEAL | -135 | 78 | 4 | {} |
| 87 | NASCHANT_SOUL | WOOD | NS_WOOD_SOUL_BREATH | 万木元婴诀 | PASSIVE/TUNA | 0 | 0 | 0 | {"cultivationRatePercent":7,"mp":30} |
| 88 | NASCHANT_SOUL | WATER | NS_WATER_SEA_SOUL | 沧海魂潮 | ATTACK/COMBAT | 176 | 74 | 3 | {} |
| 89 | NASCHANT_SOUL | WATER | NS_WATER_LIFE_TIDE | 归海续命 | SUPPORT/HEAL | -150 | 86 | 4 | {} |
| 90 | NASCHANT_SOUL | WATER | NS_WATER_SOUL_MIRROR | 海镜元神诀 | PASSIVE/MIND | 0 | 0 | 0 | {"mp":36,"defense":5} |
| 91 | NASCHANT_SOUL | FIRE | NS_FIRE_SUNFALL | 日陨真火 | ATTACK/COMBAT | 210 | 94 | 4 | {} |
| 92 | NASCHANT_SOUL | FIRE | NS_FIRE_SOUL_PRISON | 业火魂牢 | CONTROL/COMBAT | 178 | 82 | 3 | {} |
| 93 | NASCHANT_SOUL | FIRE | NS_FIRE_SOUL_CORE | 真火元婴诀 | PASSIVE/COMBAT | 0 | 0 | 0 | {"attack":6,"mp":28} |
| 94 | NASCHANT_SOUL | EARTH | NS_EARTH_CONTINENT | 山河镇魂 | ATTACK/COMBAT | 192 | 84 | 3 | {} |
| 95 | NASCHANT_SOUL | EARTH | NS_EARTH_SOUL_DOMAIN | 山河法域 | DEFENSE/DEFENSE | 0 | 78 | 3 | {} |
| 96 | NASCHANT_SOUL | EARTH | NS_EARTH_SOUL_BODY | 山河元体诀 | PASSIVE/BODY | 0 | 0 | 0 | {"hp":46,"defense":6} |
| 97 | NASCHANT_SOUL | THUNDER | NS_THUNDER_TRIB | 天劫雷枪 | ATTACK/COMBAT | 230 | 108 | 4 | {} |
| 98 | NASCHANT_SOUL | THUNDER | NS_THUNDER_CAGE | 劫雷锁神 | CONTROL/COMBAT | 190 | 96 | 4 | {} |
| 99 | NASCHANT_SOUL | THUNDER | NS_THUNDER_SOUL | 雷劫元神诀 | PASSIVE/MIND | 0 | 0 | 0 | {"attack":6,"mp":34} |
| 100 | NASCHANT_SOUL | WIND | NS_WIND_VOID_CUT | 虚风裂空 | ATTACK/COMBAT | 202 | 90 | 3 | {} |
| 101 | NASCHANT_SOUL | WIND | NS_WIND_VOID_BIND | 虚风缚神 | CONTROL/COMBAT | 168 | 76 | 3 | {} |
| 102 | NASCHANT_SOUL | WIND | NS_WIND_SOUL_STEP | 虚风元婴诀 | PASSIVE/TUNA | 0 | 0 | 0 | {"attack":5,"cultivationRatePercent":6} |
| 103 | NASCHANT_SOUL | ICE | NS_ICE_ABSOLUTE | 绝寒魂刃 | ATTACK/COMBAT | 196 | 88 | 3 | {} |
| 104 | NASCHANT_SOUL | ICE | NS_ICE_SOUL_ARMOR | 玄冥魂甲 | DEFENSE/DEFENSE | 0 | 82 | 4 | {} |
| 105 | NASCHANT_SOUL | ICE | NS_ICE_SOUL_HEART | 玄冥元神诀 | PASSIVE/MIND | 0 | 0 | 0 | {"mp":34,"defense":6} |
| 106 | NASCHANT_SOUL | MIXED | NS_MIXED_PRIMORDIAL | 太虚混元印 | ATTACK/COMBAT | 218 | 102 | 4 | {} |
| 107 | NASCHANT_SOUL | MIXED | NS_MIXED_SOUL_BALANCE | 太虚调魂 | SUPPORT/HEAL | -128 | 72 | 3 | {} |
| 108 | NASCHANT_SOUL | MIXED | NS_MIXED_SOUL_CYCLE | 太虚混元经 | PASSIVE/TUNA | 0 | 0 | 0 | {"hp":38,"mp":38,"cultivationRatePercent":5} |

## 配套落地建议

1. 先修境界 code 不一致问题，再插技能数据；否则元婴技能可能被判定为境界不足或排序异常。
2. 第一版只新增 `skill` 种子，不急着改引擎。这样风险最低，玩家马上能看到技能池扩容。
3. 第二版再给 `CONTROL` 和 `DEFENSE` 补效果字段，否则“控制”和“高阶护盾”的实际差异不够。
4. NPC 技能池应同步改造：练气怪物保留 1-2 门，筑基金丹 2-3 门，元婴 3-4 门，并用 `npc_skill.ordinal` 控制 fallback 顺序。
5. 若保留 `MIXED` 元素，建议把混沌灵根的亲和元素加入 `MIXED`，否则混元技能没有灵根亲和收益。
