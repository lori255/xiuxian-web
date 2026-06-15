-- 后期内容大扩展 Phase 0 · 0b/0e/0h/0j：境界框架的 game_config 键。
-- 约定（见 [[game-config-convention]]）：
--   * 曲线/容差/角色系数/突破文案 = 代码为准，用 ON DUPLICATE KEY UPDATE 重跑覆盖。
--   * 运营可热调（突破增量/经济周上限/catch-up 开关）= INSERT IGNORE，不覆盖线上已调值。
-- 注：本期新键均经"带默认值"的读取路径消费（intValue/value/doubleValue），单测桩缺键回退默认即可。

-- ============ A) 玩家大境界突破增量（数据驱动玩家功率曲线；reader=CultivationService.advanceRealm）============
-- 新 6 境界默认 40/30/8/5：与历史值及 canonical(g) 大境界跃迁逐位对齐（裸四维线性、不碾压不送）。运营可调。
INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('progression.major_breakthrough.SOUL_FORMATION.hp','40','化神大境界突破HP增量',1),
  ('progression.major_breakthrough.SOUL_FORMATION.mp','30','化神大境界突破MP增量',1),
  ('progression.major_breakthrough.SOUL_FORMATION.attack','8','化神大境界突破攻击增量',1),
  ('progression.major_breakthrough.SOUL_FORMATION.defense','5','化神大境界突破防御增量',1),
  ('progression.major_breakthrough.VOID_REFINEMENT.hp','40','炼虚大境界突破HP增量',1),
  ('progression.major_breakthrough.VOID_REFINEMENT.mp','30','炼虚大境界突破MP增量',1),
  ('progression.major_breakthrough.VOID_REFINEMENT.attack','8','炼虚大境界突破攻击增量',1),
  ('progression.major_breakthrough.VOID_REFINEMENT.defense','5','炼虚大境界突破防御增量',1),
  ('progression.major_breakthrough.INTEGRATION.hp','40','合体大境界突破HP增量',1),
  ('progression.major_breakthrough.INTEGRATION.mp','30','合体大境界突破MP增量',1),
  ('progression.major_breakthrough.INTEGRATION.attack','8','合体大境界突破攻击增量',1),
  ('progression.major_breakthrough.INTEGRATION.defense','5','合体大境界突破防御增量',1),
  ('progression.major_breakthrough.MAHAYANA.hp','40','大乘大境界突破HP增量',1),
  ('progression.major_breakthrough.MAHAYANA.mp','30','大乘大境界突破MP增量',1),
  ('progression.major_breakthrough.MAHAYANA.attack','8','大乘大境界突破攻击增量',1),
  ('progression.major_breakthrough.MAHAYANA.defense','5','大乘大境界突破防御增量',1),
  ('progression.major_breakthrough.TRIBULATION.hp','40','渡劫大境界突破HP增量',1),
  ('progression.major_breakthrough.TRIBULATION.mp','30','渡劫大境界突破MP增量',1),
  ('progression.major_breakthrough.TRIBULATION.attack','8','渡劫大境界突破攻击增量',1),
  ('progression.major_breakthrough.TRIBULATION.defense','5','渡劫大境界突破防御增量',1),
  ('progression.major_breakthrough.ASCENSION.hp','40','飞升大境界突破HP增量',1),
  ('progression.major_breakthrough.ASCENSION.mp','30','飞升大境界突破MP增量',1),
  ('progression.major_breakthrough.ASCENSION.attack','8','飞升大境界突破攻击增量',1),
  ('progression.major_breakthrough.ASCENSION.defense','5','飞升大境界突破防御增量',1);

-- ============ E) 突破成功率随境界递减系数（0h；reader=CultivationService.breakthrough；默认0=不改现状）============
INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('cultivation.breakthrough.realm_penalty_per_order','0','每升一大境界突破成功率额外下降的百分点(默认0=维持现公式)',1);

-- ============ F) 老玩家过渡/catch-up（0j；默认保守关闭；reader 待 0j 实现）============
INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('progression.catchup.enabled','0','落后玩家修为加成开关(默认关)',1),
  ('progression.catchup.behind_realms','2','落后全服最高境界N个大境界触发catch-up',1),
  ('progression.catchup.exp_multiplier','1.2','catch-up修为倍率',1),
  ('progression.overflow_exp.compensate','0','上线是否补偿历史溢出经验(默认否)',1);

-- ============ G) 新材料周获取上限（0e；默认沿用通用上限20；reader 待纵切资源接线）============
INSERT IGNORE INTO game_config (config_key, config_value, description, enabled) VALUES
  ('material.weekly_SOUL_FORMATION_cap','20','化神新材料周获取上限',1),
  ('material.weekly_VOID_REFINEMENT_cap','20','炼虚新材料周获取上限',1),
  ('material.weekly_INTEGRATION_cap','20','合体新材料周获取上限',1),
  ('material.weekly_MAHAYANA_cap','20','大乘新材料周获取上限',1),
  ('material.weekly_TRIBULATION_cap','20','渡劫新材料周获取上限',1),
  ('material.weekly_ASCENSION_cap','20','飞升新材料周获取上限',1);

-- ============ B) 平衡容差（代码为准；reader=BalanceProbe）============
-- ============ C) 怪物角色系数（reader=MonsterCurveProbe；npc 四维≈canonical(g)×role_coeff）============
-- ============ D) 装备 tier 战力比（reader=纵切装备数值/MonsterCurveProbe 装备校验）============
-- ============ H) 突破文案（保留练气/筑基/金丹个性文案；reader=CultivationService）============
INSERT INTO game_config (config_key, config_value, description, enabled) VALUES
  ('balance.hunt.adjacent_ratio_min','1.9','相邻境界狩猎基础奖励比下限',1),
  ('balance.hunt.adjacent_ratio_max','2.3','相邻境界狩猎基础奖励比上限',1),
  ('balance.breakthrough.success_min','0.50','突破成功率合理下限',1),
  ('balance.breakthrough.success_max','0.95','突破成功率合理上限',1),
  ('balance.monster.curve_tolerance_percent','12','怪物四维偏离canonical(g)×role_coeff容差%',1),
  ('monster.role_coeff.MONSTER','1.0','小怪四维系数',1),
  ('monster.role_coeff.GUARDIAN','1.6','守关四维系数',1),
  ('monster.role_coeff.ELITE','1.3','精英四维系数',1),
  ('monster.role_coeff.BOSS','3.0','Boss四维系数',1),
  ('equipment.tier_ratio','1.9','装备tier相邻境界主属性战力比基数',1),
  ('cultivation.breakthrough.success_text.QI_REFINING','{root}灵根微微发烫，周身窍穴同时洞开，练气瓶颈如薄冰般裂开。','练气突破成功文案',1),
  ('cultivation.breakthrough.success_text.FOUNDATION','道基深处传来清响，{root}灵根牵引天地灵机，金丹雏形在气海中一闪而过。','筑基突破成功文案',1),
  ('cultivation.breakthrough.success_text.GOLDEN_CORE','金丹悬照识海，心魔刚起便被灵压镇下，你抓住那一瞬明悟向前踏出半步。','金丹突破成功文案',1),
  ('cultivation.breakthrough.failed_text.QI_REFINING','灵力冲到瓶颈前忽然散乱，{root}灵根护住心脉，却没能撑开最后一线关口。','练气突破失败文案',1),
  ('cultivation.breakthrough.failed_text.FOUNDATION','道基震颤，{root}灵根一时难以镇住反噬，凝聚的金丹灵机散回四肢百骸。','筑基突破失败文案',1),
  ('cultivation.breakthrough.failed_text.GOLDEN_CORE','识海中杂念骤起，金丹光华被心魔遮蔽，你不得不提前中断冲关。','金丹突破失败文案',1)
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
