-- 一期·多人战斗引擎：技能作用域 target_scope。
-- 1v1 时所有技能等价于「单体敌方/自身」，作用域仅在多单位（结伴狩猎/周本/论剑）下区分目标集合。
--
-- 取值：
--   SINGLE_ENEMY 单体敌方（需 targetUnitId，缺省=敌方首个存活）—— 现有全部伤害/控制技默认归此类
--   ALL_ENEMY    敌方全体（数值 ×battle.aoe_damage_percent%）
--   SELF         仅自身
--   SINGLE_ALLY  单体我方（默认目标自己，可指向队友）—— HEAL/SHIELD/HOT 等护持类
--   ALL_ALLY     我方全体（数值 ×battle.aoe_damage_percent%）

ALTER TABLE skill
    ADD COLUMN target_scope VARCHAR(24) NOT NULL DEFAULT 'SINGLE_ENEMY' COMMENT '技能作用域：SINGLE_ENEMY/ALL_ENEMY/SELF/SINGLE_ALLY/ALL_ALLY' AFTER element;

-- 回填：治疗/护盾/支援类置为 SINGLE_ALLY（默认目标自己，完全向后兼容 1v1）。
-- 依据技能类型与 skill_effect 的效果类型综合判断。
UPDATE skill
SET target_scope = 'SINGLE_ALLY'
WHERE type IN ('SUPPORT', 'DEFENSE')
   OR id IN (
       SELECT skill_id FROM (
           SELECT DISTINCT se.skill_id
           FROM skill_effect se
           WHERE se.effect_type IN ('HEAL', 'SHIELD', 'HOT')
             AND (se.target IS NULL OR se.target = 'SELF')
       ) AS healers
   );

-- 本命丹修「丹火护心」一期上线后由 SELF 升级为 SINGLE_ALLY（可治疗队友）。
UPDATE skill SET target_scope = 'SINGLE_ALLY' WHERE code = 'NATAL_FURNACE_SKILL';

-- 多单位引擎与结伴狩猎相关配置。
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('battle.room.max_ally_units', '3', '同场共战房我方最大战斗单位数', 1),
    ('battle.aoe_damage_percent', '60', '群体技（ALL_ENEMY/ALL_ALLY）相对单体的数值百分比', 1),
    ('hunt.daily_limit', '3', '结伴狩猎每人每日次数', 1),
    ('hunt.reward_multiplier_percent', '120', '结伴狩猎人均产出相对单人同级野怪的百分比', 1),
    ('hunt.enemy_stat_percent', '110', '结伴狩猎敌方野怪属性百分比', 1),
    ('puppet.lend_reward_percent', '30', '被借离线快照玩家获得的材料分成百分比', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
