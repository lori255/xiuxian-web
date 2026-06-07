-- V29 装备强化/修理材料按境界分档：
--   原本所有境界统一用练气期的 WOLF_FANG(强化) / SPIRIT_HERB(修理)，缺乏养成经济深度。
--   改为按装备 realm_required 选择材料；新增 per-realm game_config 键，旧键保留作兜底默认。
-- 配套：新增 1 个元婴专属材料 VOID_SOUL_CRYSTAL 及其获取途径（宗门商店 + 元婴地图采集）。
-- 代码侧 InventoryService.requireUpgradeMaterial / repairEquipment 同步改为按境界选键（见同批提交）。

-- 1) 元婴专属材料
INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6048, 'VOID_SOUL_CRYSTAL', '虚渊魂晶', 'MATERIAL', 'LEGENDARY', 'NASCHANT_SOUL', JSON_OBJECT('effects', JSON_ARRAY()), '虚渊秘藏、星陨遗藏采集、宗门商店', '蕴含虚渊魂力的结晶，是淬炼与修复元婴法器的关键材料。', 1)
ON DUPLICATE KEY UPDATE
    code = VALUES(code),
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
    description = VALUES(description),
    enabled = VALUES(enabled);

-- 2) 元婴材料获取：宗门商店
INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9322, 4, 6048, 200, 5, 1)
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);

-- 3) 元婴材料获取：元婴地图节点采集（id 用 180000+ 段，避开 V22 的 170000+ GATHER 段，避免主键冲突）
INSERT INTO map_node_item_drop (id, map_node_id, item_template_id, drop_type, quantity_min, quantity_max, weight, enabled)
SELECT 180000 + mn.id, mn.id, item.id, 'GATHER', 1, 1, 60, 1
FROM map_node mn
JOIN item_template item ON item.code = 'VOID_SOUL_CRYSTAL'
WHERE mn.code IN (
    'STAR_SAND_OUTPOST_NODE', 'SILVER_SAND_BELT_NODE', 'STAR_WHALE_GRAVE_NODE', 'FALLEN_MAST_RUINS_NODE', 'ANCIENT_STAR_DOCK_NODE',
    'BROKEN_STAR_GATE_NODE', 'VOID_TIDE_OBSERVATORY_NODE', 'NETHER_STAR_BEACON_NODE'
)
ON DUPLICATE KEY UPDATE quantity_min = VALUES(quantity_min), quantity_max = VALUES(quantity_max), weight = VALUES(weight), enabled = VALUES(enabled);

-- 4) per-realm 强化材料配置（旧键 equipment.upgrade.material_code 保留作兜底）
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('equipment.upgrade.material_code.QI_REFINING', 'WOLF_FANG', '练气装备强化材料物品码', 1),
    ('equipment.upgrade.material_code.FOUNDATION', 'FIRE_BONE_CHIP', '筑基装备强化材料物品码', 1),
    ('equipment.upgrade.material_code.GOLDEN_CORE', 'CORE_LIGHT_FRAGMENT', '金丹装备强化材料物品码', 1),
    ('equipment.upgrade.material_code.NASCHANT_SOUL', 'VOID_SOUL_CRYSTAL', '元婴装备强化材料物品码', 1),
    ('equipment.repair.material_code.QI_REFINING', 'SPIRIT_HERB', '练气装备修理材料物品码', 1),
    ('equipment.repair.material_code.FOUNDATION', 'ASH_BONE_DUST', '筑基装备修理材料物品码', 1),
    ('equipment.repair.material_code.GOLDEN_CORE', 'CORE_LIGHT_FRAGMENT', '金丹装备修理材料物品码', 1),
    ('equipment.repair.material_code.NASCHANT_SOUL', 'VOID_SOUL_CRYSTAL', '元婴装备修理材料物品码', 1)
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
