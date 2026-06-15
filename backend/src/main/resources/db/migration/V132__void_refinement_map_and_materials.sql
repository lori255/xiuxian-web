-- 后期内容大扩展 Phase 2 · 炼虚纵切 Task1：炼虚大洲 + 节点 + 标签 + 探幽事件 + 材料 + 采集闭环 + 接入路线。
-- 复用化神(V127)模式。ID 段：region 2505；node 16415-16418；material 66011-66014；炼虚内容段 66000-67999 无占位丹冲突。

INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order) VALUES
  (2505, 'VOID_REFINEMENT_CONTINENT', NULL, '炼虚天域', 'CONTINENT', 'CONTINENT', 'VOID_REFINEMENT', 3.60, 15, '炼神返虚之地，虚空裂界、周天星墟与返虚道场交错，灵机如海。', 630)
ON DUPLICATE KEY UPDATE name=VALUES(name), min_realm=VALUES(min_realm), cultivation_rate=VALUES(cultivation_rate), risk_level=VALUES(risk_level), description=VALUES(description), sort_order=VALUES(sort_order);

INSERT INTO map_node (id, code, region_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, unlock_rule_json, description, sort_order, enabled, has_teleport, capabilities, archetype_code) VALUES
  (16415, 'VR_STARWELL_NODE',   2505, '周天星墟', 'HERB_FIELD', '', '炼虚天域', '周天星墟', 18, 140, '{"minRealm":"VOID_REFINEMENT"}', '星力垂落的灵墟，返虚灵参与周天星砂滋长。', 631, 1, 0, 3, 'STEADY'),
  (16416, 'VR_RIFT_MINE_NODE',  2505, '虚空裂界', 'MINE',       '', '炼虚天域', '虚空裂界', 19, 144, '{"minRealm":"VOID_REFINEMENT"}', '法则崩裂的界域深处，蕴藏返虚晶髓。', 632, 1, 0, 3, 'JACKPOT'),
  (16417, 'VR_VOID_RUINS_NODE', 2505, '返虚道墟', 'RUINS',      '', '炼虚天域', '返虚道墟', 20, 148, '{"minRealm":"VOID_REFINEMENT"}', '返虚先修遗留的道墟，太虚道种沉眠其中。', 633, 1, 0, 3, 'SET_COLLECT'),
  (16418, 'VR_VOID_MARKET_NODE',2505, '太虚坛市', 'MARKET',     '', '炼虚天域', '太虚坛市', 14, 116, '{"minRealm":"VOID_REFINEMENT"}', '炼虚修士的坊市枢纽，连通诸天，星石云集。', 630, 1, 1, 3, NULL)
ON DUPLICATE KEY UPDATE name=VALUES(name), region_id=VALUES(region_id), node_type=VALUES(node_type), continent_name=VALUES(continent_name), zone_name=VALUES(zone_name), danger_level=VALUES(danger_level), spirit_density=VALUES(spirit_density), unlock_rule_json=VALUES(unlock_rule_json), description=VALUES(description), sort_order=VALUES(sort_order), enabled=VALUES(enabled), has_teleport=VALUES(has_teleport), capabilities=VALUES(capabilities), archetype_code=VALUES(archetype_code);

INSERT INTO map_node_resource_tag (id, map_node_id, tag, ordinal) VALUES
  (5510000000016415, 16415, '返虚灵参', 1), (5510000000016416, 16415, '周天星砂', 2),
  (5510000000016425, 16416, '返虚晶髓', 1),
  (5510000000016435, 16417, '太虚道种', 1), (5510000000016436, 16417, '虚空符砂', 2)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO map_node_encounter_tag (id, map_node_id, tag, ordinal) VALUES
  (5520000000016415, 16415, '星墟灵兽', 1),
  (5520000000016425, 16416, '裂界凶物', 1),
  (5520000000016435, 16417, '道墟残灵', 1)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled) VALUES
  (71500000000016415, 'SIG_VR_STAR_HERB', 16415, '周天采参', 'GATHER',
   '星墟之间一株返虚灵参随周天星力明灭，似在等待有缘人。',
   '[{"code":"PICK","risk":10,"label":"凝神采参","reward":{"exp":1800,"items":[{"code":"VR_SPIRIT_GINSENG","quantity":2}]}},{"code":"GAZE","risk":0,"label":"观星悟道","reward":{"exp":2400}}]',
   'ANY', 20, 1),
  (71500000000016425, 'SIG_VR_RIFT_CORE', 16416, '裂界取髓', 'RISK',
   '裂界深处返虚晶髓悬浮，法则乱流环绕，强取或被绞碎。',
   '[{"code":"SEIZE","risk":38,"label":"破乱流取髓","reward":{"exp":3200,"items":[{"code":"VR_VOID_MARROW","quantity":2}],"spiritStone":1200}},{"code":"STEADY","risk":10,"label":"稳妥开采","reward":{"exp":1600,"items":[{"code":"VR_VOID_MARROW","quantity":1}]}}]',
   'DEEP', 18, 1),
  (71500000000016435, 'SIG_VR_DAO_SEED', 16417, '道墟寻种', 'GATHER',
   '道墟中心一枚太虚道种缓缓旋转，先修残念守护其侧。',
   '[{"code":"TAKE","risk":18,"label":"小心请种","reward":{"exp":3000,"items":[{"code":"VR_DAO_SEED","quantity":1},{"code":"VR_VOID_SAND","quantity":2}]}},{"code":"COMPREHEND","risk":0,"label":"参悟道墟","reward":{"exp":2000}}]',
   'MID', 18, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), event_type=VALUES(event_type), description=VALUES(description), choices_json=VALUES(choices_json), depth_band=VALUES(depth_band), weight=VALUES(weight), enabled=VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (66011, 'VR_SPIRIT_GINSENG', '返虚灵参', 'MATERIAL', 'RARE',      'VOID_REFINEMENT', '承星力而生的灵参，炼虚炼丹主料。', 1),
  (66012, 'VR_VOID_SAND',      '太虚星砂', 'MATERIAL', 'RARE',      'VOID_REFINEMENT', '周天星力凝成的细砂，炼虚制符与炼丹辅料。', 1),
  (66013, 'VR_VOID_MARROW',    '返虚晶髓', 'MATERIAL', 'EPIC',      'VOID_REFINEMENT', '裂界法则凝成的晶髓，炼虚炼器主料。', 1),
  (66014, 'VR_DAO_SEED',       '太虚道种', 'MATERIAL', 'LEGENDARY', 'VOID_REFINEMENT', '返虚先修遗留的道种，炼虚破境与顶级炼制关键材料。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO drop_rule (id, owner_type, owner_id, owner_code, name, drop_mode, drop_channel, roll_count_min, roll_count_max, priority, enabled) VALUES
  (6600000000016415, 'MAP_NODE', 16415, 'VR_STARWELL_NODE',   '周天星墟采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016416, 'MAP_NODE', 16416, 'VR_RIFT_MINE_NODE',  '虚空裂界采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016417, 'MAP_NODE', 16417, 'VR_VOID_RUINS_NODE', '返虚道墟采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), drop_mode=VALUES(drop_mode), drop_channel=VALUES(drop_channel), enabled=VALUES(enabled);

INSERT INTO drop_rule_item (id, drop_rule_id, target_type, target_id, target_code, probability, weight, quantity_min, quantity_max, enabled) VALUES
  (6700000000016415, 6600000000016415, 'ITEM', 66011, 'VR_SPIRIT_GINSENG', NULL, 100, 1, 2, 1),
  (6700000000016416, 6600000000016415, 'ITEM', 66012, 'VR_VOID_SAND',      NULL, 70,  1, 2, 1),
  (6700000000016425, 6600000000016416, 'ITEM', 66013, 'VR_VOID_MARROW',    NULL, 100, 1, 2, 1),
  (6700000000016435, 6600000000016417, 'ITEM', 66014, 'VR_DAO_SEED',       NULL, 60,  1, 1, 1),
  (6700000000016436, 6600000000016417, 'ITEM', 66012, 'VR_VOID_SAND',      NULL, 80,  1, 2, 1)
ON DUPLICATE KEY UPDATE target_code=VALUES(target_code), weight=VALUES(weight), quantity_min=VALUES(quantity_min), quantity_max=VALUES(quantity_max), enabled=VALUES(enabled);

-- 接入路线：炼虚坛市(16418) ↔ 化神坛市(16414)
INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled) VALUES
  (15311, 16414, 16418, 'FLYING', 90, 400, 'VOID_REFINEMENT', '{"minRealm":"VOID_REFINEMENT"}', 1),
  (15312, 16418, 16414, 'FLYING', 90, 400, 'VOID_REFINEMENT', '{"minRealm":"VOID_REFINEMENT"}', 1),
  (15313, 16418, 16415, 'FLYING', 30, 80, 'VOID_REFINEMENT', '{"default":true}', 1),
  (15314, 16415, 16418, 'FLYING', 30, 80, 'VOID_REFINEMENT', '{"default":true}', 1),
  (15315, 16418, 16416, 'FLYING', 35, 90, 'VOID_REFINEMENT', '{"default":true}', 1),
  (15316, 16416, 16418, 'FLYING', 35, 90, 'VOID_REFINEMENT', '{"default":true}', 1),
  (15317, 16418, 16417, 'FLYING', 40, 100, 'VOID_REFINEMENT', '{"default":true}', 1),
  (15318, 16417, 16418, 'FLYING', 40, 100, 'VOID_REFINEMENT', '{"default":true}', 1)
ON DUPLICATE KEY UPDATE from_node_id=VALUES(from_node_id), to_node_id=VALUES(to_node_id), travel_seconds=VALUES(travel_seconds), spirit_stone_cost=VALUES(spirit_stone_cost), min_realm=VALUES(min_realm), enabled=VALUES(enabled);
