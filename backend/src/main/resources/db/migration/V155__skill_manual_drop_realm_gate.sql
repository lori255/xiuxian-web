-- 修复：高境界玩家探幽仍刷到低境界功法玉简的无效产出。
-- 机制：drop_rule_item.realm_min/realm_max 本已存在但未接线；DropService 现按玩家境界过滤(仅当界限非空时生效)。
-- 本迁移回填存量"功法玉简掉落"的境界界限 = 玉简对应技能的 realm_required（exact match），
-- 使每个境界的玉简只对该境界玩家掉落（金丹玩家探幽只得金丹玉简，不再刷到筑基/练气）。
-- 仅影响 SKILL_MANUAL 通道的玉简掉落项；材料/装备等掉落界限仍为空、行为不变。

UPDATE drop_rule_item dri
JOIN drop_rule dr ON dr.id = dri.drop_rule_id
JOIN item_template it ON it.id = dri.target_id
SET dri.realm_min = it.realm_required,
    dri.realm_max = it.realm_required
WHERE dr.drop_channel = 'SKILL_MANUAL'
  AND dri.target_type = 'ITEM'
  AND it.item_type = 'SKILL_MANUAL'
  AND (dri.realm_min IS NULL OR dri.realm_max IS NULL);
