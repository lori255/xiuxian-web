-- Align secret-realm entry rules and battle NPCs with node difficulty.
--
-- Historical issue:
--   * SecretRealmService matched generic terrain rules even on non-secret nodes, so high-risk
--     ferry/port nodes could enter low-tier realms.
--   * Several later secret realms missed explicit NPC bindings after V47 and fell back to
--     low-tier defaults.
--   * High-risk non-secret nodes without WORLD_NODE_CORE encounters fell back to their normal
--     WORLD_NODE NPC; Stormlight Gate therefore used the low-tier Thunder Roc as its core guard.

UPDATE secret_realm_template
SET default_npc_template_id = 3006,
    boss_npc_template_id = 3006
WHERE code = 'QINGXI_WATER_REALM';

UPDATE secret_realm_template
SET default_npc_template_id = 3008,
    boss_npc_template_id = 3008
WHERE code = 'FLAME_BONE_CRYPT';

UPDATE secret_realm_template
SET default_npc_template_id = 3012,
    boss_npc_template_id = 3012
WHERE code = 'ASH_REFINING_VAULT';

UPDATE secret_realm_template
SET default_npc_template_id = 3013,
    boss_npc_template_id = 3014
WHERE code = 'CORE_LIGHT_DAIS';

UPDATE map_node
SET capabilities = capabilities & ~4
WHERE code IN ('STORMLIGHT_GATE_NODE', 'BLACK_ICE_FERRY_NODE', 'GHOST_MIST_OUTER_FERRY_NODE')
  AND (capabilities & 4) > 0;

INSERT INTO npc_template (
    id,
    code,
    name,
    npc_type,
    realm,
    realm_level,
    max_hp,
    max_mp,
    attack,
    defense,
    decision_tree_json,
    profile_text,
    opening_line,
    defeat_line,
    victory_line,
    respawn_seconds
)
VALUES (
    3027, 'STORMLIGHT_GATE_WARDEN', '风雷天门守将', 'GUARDIAN',
    'GOLDEN_CORE', 7,
    760, 230, 80, 50,
    JSON_OBJECT('rules', JSON_ARRAY(
        JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'CORE_PATTERN_GUARD'),
        JSON_OBJECT('when', 'enemy_has_shield', 'action', 'GOLDEN_CORE_PRESSURE'),
        JSON_OBJECT('when', 'default', 'action', 'THUNDER_STRIKE')
    )),
    '镇守风雷天门的金丹守将，借天门雷火检验跨洲修士的灵压稳定度。',
    '风雷天门守将踏出云阙，掌中雷火沿门柱层层亮起。',
    '守将身后的风雷门环黯下，天门重新归于沉寂。',
    '天门雷火压落，你的护体灵光被震得接连后退。',
    3000
)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    npc_type = VALUES(npc_type),
    realm = VALUES(realm),
    realm_level = VALUES(realm_level),
    max_hp = VALUES(max_hp),
    max_mp = VALUES(max_mp),
    attack = VALUES(attack),
    defense = VALUES(defense),
    decision_tree_json = VALUES(decision_tree_json),
    profile_text = VALUES(profile_text),
    opening_line = VALUES(opening_line),
    defeat_line = VALUES(defeat_line),
    victory_line = VALUES(victory_line),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO npc_skill (id, npc_template_id, skill_id, ordinal)
SELECT
    8402700000000000000 + skill_order.ordinal,
    3027,
    skill.id,
    skill_order.ordinal
FROM (
    SELECT 'CORE_PATTERN_GUARD' AS code, 1 AS ordinal
    UNION ALL SELECT 'GOLDEN_CORE_PRESSURE', 2
    UNION ALL SELECT 'THUNDER_STRIKE', 3
) skill_order
JOIN skill ON skill.code = skill_order.code
ON DUPLICATE KEY UPDATE
    ordinal = VALUES(ordinal);

INSERT INTO drop_rule (
    id,
    owner_type,
    owner_id,
    owner_code,
    name,
    drop_mode,
    drop_channel,
    roll_count_min,
    roll_count_max,
    priority,
    enabled
)
SELECT
    8402700000000001000,
    'NPC',
    npc.id,
    npc.code,
    CONCAT(npc.name, ' 掉落'),
    'INDEPENDENT',
    'BATTLE',
    1,
    1,
    0,
    1
FROM npc_template npc
WHERE npc.code = 'STORMLIGHT_GATE_WARDEN'
ON DUPLICATE KEY UPDATE
    owner_type = VALUES(owner_type),
    owner_id = VALUES(owner_id),
    owner_code = VALUES(owner_code),
    name = VALUES(name),
    drop_mode = VALUES(drop_mode),
    drop_channel = VALUES(drop_channel),
    roll_count_min = VALUES(roll_count_min),
    roll_count_max = VALUES(roll_count_max),
    priority = VALUES(priority),
    enabled = VALUES(enabled);

INSERT INTO drop_rule_item (
    id,
    drop_rule_id,
    target_type,
    target_id,
    target_code,
    probability,
    weight,
    quantity_min,
    quantity_max,
    priority,
    enabled
)
SELECT
    8402700000000002000 + drop_item.ordinal,
    drop_rule.id,
    drop_item.target_type,
    item.id,
    drop_item.target_code,
    drop_item.probability,
    NULL,
    drop_item.quantity_min,
    drop_item.quantity_max,
    drop_item.ordinal,
    1
FROM (
    SELECT 'CURRENCY' AS target_type, 'SPIRIT_STONE' AS target_code, 1.000000 AS probability, 230 AS quantity_min, 340 AS quantity_max, 1 AS ordinal
    UNION ALL SELECT 'ITEM', 'CORE_LIGHT_FRAGMENT', 0.360000, 1, 1, 2
    UNION ALL SELECT 'ITEM', 'CORE_TREAD_BOOTS', 0.040000, 1, 1, 3
    UNION ALL SELECT 'ITEM', 'CORE_BREAKTHROUGH_PILL', 0.060000, 1, 1, 4
) drop_item
JOIN drop_rule
  ON drop_rule.owner_type = 'NPC'
 AND drop_rule.owner_code = 'STORMLIGHT_GATE_WARDEN'
 AND drop_rule.drop_channel = 'BATTLE'
LEFT JOIN item_template item
  ON item.code = drop_item.target_code
 AND drop_item.target_type = 'ITEM'
ON DUPLICATE KEY UPDATE
    drop_rule_id = VALUES(drop_rule_id),
    target_type = VALUES(target_type),
    target_id = VALUES(target_id),
    target_code = VALUES(target_code),
    probability = VALUES(probability),
    weight = VALUES(weight),
    quantity_min = VALUES(quantity_min),
    quantity_max = VALUES(quantity_max),
    priority = VALUES(priority),
    enabled = VALUES(enabled);

INSERT INTO map_node_npc_encounter (
    id,
    map_node_id,
    npc_template_id,
    source_type,
    priority,
    weight,
    enabled
)
SELECT
    8402700000000003000,
    node.id,
    npc.id,
    'WORLD_NODE_CORE',
    150,
    100,
    1
FROM map_node node
JOIN npc_template npc ON npc.code = 'STORMLIGHT_GATE_WARDEN'
WHERE node.code = 'STORMLIGHT_GATE_NODE'
ON DUPLICATE KEY UPDATE
    priority = VALUES(priority),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

UPDATE map_node_npc_encounter encounter
JOIN map_node node ON node.id = encounter.map_node_id
JOIN npc_template npc ON npc.code = 'STORMLIGHT_GATE_WARDEN'
SET encounter.enabled = 0
WHERE node.code = 'STORMLIGHT_GATE_NODE'
  AND encounter.source_type = 'WORLD_NODE_CORE'
  AND encounter.npc_template_id <> npc.id;
