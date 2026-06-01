UPDATE event_chain_template
SET min_realm = 'FOUNDATION'
WHERE code = 'WASTELAND_BEAST_HUNT';

UPDATE map_node
SET node_type = 'FERRY'
WHERE code = 'QINGXI_FERRY_NODE';

INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_tile_rule_json, entry_cost_json, step_count, drop_table_json, first_clear_reward_json, enabled)
VALUES
    (9303, 'MINE_HEART_REALM', '灵矿心窟', 'QI_REFINING', JSON_OBJECT('specialLocation', 'MINE', 'terrain', 'mountain'), JSON_OBJECT('spiritStone', 20), 3, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '听矿辨脉', 'reward', JSON_OBJECT('exp', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '避开塌方', 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 18)),
        JSON_OBJECT('step', 3, 'type', 'BOSS', 'title', '矿心灵傀', 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2))))
    ), JSON_OBJECT('exp', 150, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_AXE', 'quantity', 1))), 1),
    (9304, 'QINGXI_WATER_REALM', '清溪水府', 'QI_REFINING', JSON_OBJECT('terrain', 'water'), JSON_OBJECT('spiritStone', 16), 3, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '听潮入府', 'reward', JSON_OBJECT('exp', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)))),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '避开暗流', 'reward', JSON_OBJECT('exp', 58, 'spiritStone', 14)),
        JSON_OBJECT('step', 3, 'type', 'BOSS', 'title', '礁壳水影', 'reward', JSON_OBJECT('exp', 92, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2))))
    ), JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STREAM_CLOUD_BOOTS', 'quantity', 1))), 1),
    (9305, 'FLAME_BONE_CRYPT', '炎骨窟', 'FOUNDATION', JSON_OBJECT('terrain', 'wasteland'), JSON_OBJECT('spiritStone', 36), 4, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'TRAP', 'title', '踏入热砂', 'reward', JSON_OBJECT('exp', 70, 'spiritStone', 18)),
        JSON_OBJECT('step', 2, 'type', 'GATHER', 'title', '拾取温骨', 'reward', JSON_OBJECT('exp', 82, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '骨火回潮', 'reward', JSON_OBJECT('exp', 96, 'spiritStone', 26)),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '炎骨兽影', 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 2))))
    ), JSON_OBJECT('exp', 220, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_realm = VALUES(min_realm),
    entrance_tile_rule_json = VALUES(entrance_tile_rule_json),
    entry_cost_json = VALUES(entry_cost_json),
    step_count = VALUES(step_count),
    drop_table_json = VALUES(drop_table_json),
    first_clear_reward_json = VALUES(first_clear_reward_json),
    enabled = VALUES(enabled);
