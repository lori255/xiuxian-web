-- 丹药回复改为按最大气血/灵力的百分比生效（HEAL_HP / RESTORE_MP 的 value 现解释为百分比）。
-- 重写存量丹药的 effect_json，把原先的固定点数换算成合理百分比；ADD_EXP 等仍为绝对值。

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'HEAL_HP', 'value', 35)))
  WHERE code = 'LOW_HEAL_PILL';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'RESTORE_MP', 'value', 40), JSON_OBJECT('type', 'ADD_EXP', 'value', 40)))
  WHERE code = 'LOW_QI_PILL';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'ADD_EXP', 'value', 180), JSON_OBJECT('type', 'RESTORE_MP', 'value', 70)))
  WHERE code = 'BREAKTHROUGH_PILL';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'HEAL_HP', 'value', 25), JSON_OBJECT('type', 'ADD_EXP', 'value', 55)))
  WHERE code = 'BONE_TEMPERING_POWDER';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'RESTORE_MP', 'value', 60), JSON_OBJECT('type', 'ADD_EXP', 'value', 90)))
  WHERE code = 'MINOR_MERIDIAN_PILL';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'HEAL_HP', 'value', 45), JSON_OBJECT('type', 'RESTORE_MP', 'value', 35)))
  WHERE code = 'FIRE_CALM_POWDER';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'RESTORE_MP', 'value', 70), JSON_OBJECT('type', 'ADD_EXP', 'value', 120)))
  WHERE code = 'VEIN_STABILIZING_PILL';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'HEAL_HP', 'value', 30), JSON_OBJECT('type', 'RESTORE_MP', 'value', 50)))
  WHERE code = 'TIDEWARD_PILL';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'HEAL_HP', 'value', 55), JSON_OBJECT('type', 'RESTORE_MP', 'value', 50)))
  WHERE code = 'ASH_GUARD_POWDER';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'RESTORE_MP', 'value', 60), JSON_OBJECT('type', 'ADD_EXP', 'value', 95)))
  WHERE code = 'VAULT_STILLNESS_PILL';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'RESTORE_MP', 'value', 70), JSON_OBJECT('type', 'ADD_EXP', 'value', 140)))
  WHERE code = 'CORE_SEED_PILL';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'RESTORE_MP', 'value', 75), JSON_OBJECT('type', 'ADD_EXP', 'value', 180)))
  WHERE code = 'CORE_PRESSURE_PILL';

UPDATE item_template SET effect_json = JSON_OBJECT('effects', JSON_ARRAY(
    JSON_OBJECT('type', 'RESTORE_MP', 'value', 70)))
  WHERE code = 'MERIDIAN_GUARD_PILL';
