-- 金丹 9 层破境应消耗金丹段破境丹。
-- V28 新增 CORE_BREAKTHROUGH_PILL 后，V23 的旧需求仍指向低阶通脉丸，导致金丹玩家看到错误材料。

UPDATE breakthrough_requirement requirement
JOIN item_template old_item ON old_item.id = requirement.item_template_id
JOIN item_template core_pill ON core_pill.code = 'CORE_BREAKTHROUGH_PILL'
SET requirement.item_template_id = core_pill.id,
    requirement.quantity = 1,
    requirement.sort_order = 10,
    requirement.enabled = 1
WHERE requirement.source_realm = 'GOLDEN_CORE'
  AND requirement.min_realm_level = 9
  AND old_item.code = 'MINOR_MERIDIAN_PILL';
