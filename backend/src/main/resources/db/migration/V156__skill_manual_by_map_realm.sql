-- 改为"按地图境界出玉简"：每个境界的玉简挂在该境界地图(region)的探幽节点，玩家去对应境界地图探幽即得该境界玉简。
-- 撤销 V155 的"按玩家境界过滤"(realm_min/max 用于按玩家 gate)；境界区分改由"玉简挂载节点的地图境界"实现。
-- 修复核心错配：金丹/元婴玉简此前误挂在筑基境界的 CORE_LIGHT_DAIS_NODE(region=FOUNDATION)，现各归本境界 region 的遗墟节点：
--   金丹 → FALLEN_MAST_RUINS_NODE(16305, GOLDEN_CORE region)
--   元婴 → UNDERWORLD_ARCHIVE_NODE(16409, NASCHANT_SOUL region)
-- 其余境界玉简本就挂在本境界地图(练气/筑基/化神…飞升)，无需调整。
-- 兼容性：存量库由本迁移搬运既有掉落；全新库的玉简由 SkillManualProvisioningService 启动时按更新后的 world_node_code 直接产到正确节点。

-- 1) 撤销玩家境界界限：清空所有功法玉简掉落项的 realm_min/realm_max（不再按玩家境界过滤）。
UPDATE drop_rule_item dri
JOIN item_template it ON it.id = dri.target_id
SET dri.realm_min = NULL, dri.realm_max = NULL
WHERE it.item_type = 'SKILL_MANUAL';

-- 2) 更新玉简世界掉落节点配置（金丹/元婴指向本境界 region 节点）。
INSERT INTO game_config (config_key, config_value, description, enabled) VALUES
  ('skill.manual.world_node_code.GOLDEN_CORE',   'FALLEN_MAST_RUINS_NODE',  '金丹功法玉简世界掉落节点(金丹境界地图)', 1),
  ('skill.manual.world_node_code.NASCHANT_SOUL', 'UNDERWORLD_ARCHIVE_NODE', '元婴功法玉简世界掉落节点(元婴境界地图)', 1)
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);

-- 3) 在金丹/元婴境界节点创建 SKILL_MANUAL 掉落规则（若不存在；provisioning 按 owner+channel 复用，不会重复建）。
INSERT INTO drop_rule (id, owner_type, owner_id, owner_code, name, drop_mode, drop_channel, roll_count_min, roll_count_max, priority, enabled) VALUES
  (6601000000016305, 'MAP_NODE', 16305, 'FALLEN_MAST_RUINS_NODE',  '断桅遗墟 SKILL_MANUAL 掉落', 'WEIGHTED', 'SKILL_MANUAL', 1, 1, 0, 1),
  (6601000000016409, 'MAP_NODE', 16409, 'UNDERWORLD_ARCHIVE_NODE', '黄泉典藏 SKILL_MANUAL 掉落', 'WEIGHTED', 'SKILL_MANUAL', 1, 1, 0, 1)
ON DUPLICATE KEY UPDATE owner_code = VALUES(owner_code), name = VALUES(name), drop_channel = VALUES(drop_channel), enabled = VALUES(enabled);

-- 4) 搬运存量：把 CORE_LIGHT_DAIS_NODE(rule 6600000000000150102) 上的金丹/元婴玉简掉落项迁到对应境界节点的规则。
UPDATE drop_rule_item dri
JOIN item_template it ON it.id = dri.target_id
SET dri.drop_rule_id = 6601000000016305
WHERE dri.drop_rule_id = 6600000000000150102 AND it.item_type = 'SKILL_MANUAL' AND it.realm_required = 'GOLDEN_CORE';

UPDATE drop_rule_item dri
JOIN item_template it ON it.id = dri.target_id
SET dri.drop_rule_id = 6601000000016409
WHERE dri.drop_rule_id = 6600000000000150102 AND it.item_type = 'SKILL_MANUAL' AND it.realm_required = 'NASCHANT_SOUL';

-- 5) 停用搬空后的 CORE_LIGHT_DAIS 玉简规则（该节点在筑基 region，不应再产出金丹/元婴玉简；SEARCH 据 enabled 规则数判定是否提供）。
UPDATE drop_rule SET enabled = 0
WHERE id = 6600000000000150102
  AND NOT EXISTS (SELECT 1 FROM drop_rule_item x WHERE x.drop_rule_id = 6600000000000150102 AND x.enabled = 1);
