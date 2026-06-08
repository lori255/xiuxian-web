-- 丹药系统按品阶（rarity）规整：重填所有 PILL 数值 + 丹毒/突破惩罚 game_config
--
-- 背景：丹药数值原为逐个手填的魔数，同品阶差异巨大、无规律；丹毒固定每颗+1层、与品阶无关。
-- 本次以 rarity 为等级主轴统一：
--   品阶档位（单效标准值）：COMMON(HP/MP 30%, EXP 40) / UNCOMMON(40, 90) / RARE(55, 160)
--     / EPIC(70, 300) / LEGENDARY(90, 500)；双效各取 ×70%；并按丹药定位 ±15% 浮动保留区分度。
--   丹毒按品阶：COMMON +5 / UNCOMMON +3 / RARE +2 / EPIC +1 / LEGENDARY +0（每颗）。
--   丹毒降低突破成功率：×2%/层，上限 30%。
-- HEAL_HP / RESTORE_MP 的 value 是「最大值百分比」，ADD_EXP 是绝对值（语义不变）。
-- 解毒丹（CLEAR_TOXIN_PILL / JADE_DETOX_PILL）数值与机制不动。

-- 1) 重填所有非解毒丹药的 effect_json（按品阶档位 + 定位浮动）
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','HEAL_HP','value',30))) WHERE code = 'LOW_HEAL_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','HEAL_HP','value',25), JSON_OBJECT('type','ADD_EXP','value',72))) WHERE code = 'BONE_TEMPERING_POWDER';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','HEAL_HP','value',32), JSON_OBJECT('type','RESTORE_MP','value',32))) WHERE code = 'FIRE_CALM_POWDER';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','RESTORE_MP','value',25), JSON_OBJECT('type','ADD_EXP','value',72))) WHERE code = 'LOW_QI_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','HEAL_HP','value',32), JSON_OBJECT('type','RESTORE_MP','value',32))) WHERE code = 'TIDEWARD_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','HEAL_HP','value',44), JSON_OBJECT('type','RESTORE_MP','value',44))) WHERE code = 'ASH_GUARD_POWDER';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','ADD_EXP','value',129), JSON_OBJECT('type','RESTORE_MP','value',35))) WHERE code = 'BREAKTHROUGH_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','RESTORE_MP','value',55))) WHERE code = 'MERIDIAN_GUARD_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','RESTORE_MP','value',44), JSON_OBJECT('type','ADD_EXP','value',101))) WHERE code = 'MINOR_MERIDIAN_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','RESTORE_MP','value',38), JSON_OBJECT('type','ADD_EXP','value',112))) WHERE code = 'VAULT_STILLNESS_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','RESTORE_MP','value',35), JSON_OBJECT('type','ADD_EXP','value',129))) WHERE code = 'VEIN_STABILIZING_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','ADD_EXP','value',241), JSON_OBJECT('type','RESTORE_MP','value',44))) WHERE code = 'CORE_BREAKTHROUGH_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','RESTORE_MP','value',49), JSON_OBJECT('type','ADD_EXP','value',210))) WHERE code = 'CORE_PRESSURE_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','HEAL_HP','value',56), JSON_OBJECT('type','RESTORE_MP','value',56))) WHERE code = 'CORE_REVIVE_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','RESTORE_MP','value',44), JSON_OBJECT('type','ADD_EXP','value',241))) WHERE code = 'CORE_SEED_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','RESTORE_MP','value',56), JSON_OBJECT('type','ADD_EXP','value',189))) WHERE code = 'NASCENT_SPIRIT_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','ADD_EXP','value',300))) WHERE code = 'STARSOUL_INSIGHT_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','HEAL_HP','value',72), JSON_OBJECT('type','RESTORE_MP','value',72))) WHERE code = 'NASCENT_REVIVE_PILL';
UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type','ADD_EXP','value',402), JSON_OBJECT('type','RESTORE_MP','value',57))) WHERE code = 'NASCENT_TRIBULATION_PILL';

-- 2) 丹毒按品阶 + 突破惩罚配置（GameConfigService 读取）
INSERT INTO game_config (config_key, config_value, description, enabled) VALUES
    ('pill.toxin.per_pill.common', '5', 'COMMON 品丹药每颗累积丹毒层数（品阶越低丹毒越多）', 1),
    ('pill.toxin.per_pill.uncommon', '3', 'UNCOMMON 品丹药每颗累积丹毒层数', 1),
    ('pill.toxin.per_pill.rare', '2', 'RARE 品丹药每颗累积丹毒层数', 1),
    ('pill.toxin.per_pill.epic', '1', 'EPIC 品丹药每颗累积丹毒层数', 1),
    ('pill.toxin.per_pill.legendary', '0', 'LEGENDARY 品丹药每颗累积丹毒层数（无毒）', 1),
    ('pill.toxin.breakthrough_penalty_per_stack', '2', '每层丹毒降低突破成功率的百分点', 1),
    ('pill.toxin.breakthrough_penalty_cap', '30', '丹毒降低突破成功率的上限百分比', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
