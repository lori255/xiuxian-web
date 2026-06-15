-- Phase 3 · 合体纵切 Task1：合体玄界 + 节点 + 标签 + 探幽事件 + 材料 + 采集闭环 + 接入路线（复用炼虚 V132 模式）。
-- ID 段：region 2506；node 16419-16422；material 68011-68014（合体内容段 68000-69999 无占位丹冲突）。

INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order) VALUES
  (2506, 'INTEGRATION_CONTINENT', NULL, '合体玄界', 'CONTINENT', 'CONTINENT', 'INTEGRATION', 3.90, 17, '法则与法身合体之地，玄合道场、法则深渊与合道祖墟交错，天地法则垂手可触。', 640)
ON DUPLICATE KEY UPDATE name=VALUES(name), min_realm=VALUES(min_realm), cultivation_rate=VALUES(cultivation_rate), risk_level=VALUES(risk_level), description=VALUES(description), sort_order=VALUES(sort_order);

INSERT INTO map_node (id, code, region_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, unlock_rule_json, description, sort_order, enabled, has_teleport, capabilities, archetype_code) VALUES
  (16419, 'IN_LOTUS_FIELD_NODE', 2506, '玄合灵田', 'HERB_FIELD', '', '合体玄界', '玄合灵田', 21, 160, '{"minRealm":"INTEGRATION"}', '法则灌注的灵田，合体灵莲与玄合星砂滋长。', 641, 1, 0, 3, 'STEADY'),
  (16420, 'IN_LAW_ABYSS_NODE',   2506, '法则深渊', 'MINE',       '', '合体玄界', '法则深渊', 22, 164, '{"minRealm":"INTEGRATION"}', '法则崩沉的深渊，凝有法则结晶。', 642, 1, 0, 3, 'JACKPOT'),
  (16421, 'IN_DAO_RUINS_NODE',   2506, '合道祖墟', 'RUINS',      '', '合体玄界', '合道祖墟', 23, 168, '{"minRealm":"INTEGRATION"}', '合道先祖遗留的祖墟，道果沉眠其中。', 643, 1, 0, 3, 'SET_COLLECT'),
  (16422, 'IN_XUAN_MARKET_NODE', 2506, '玄合坛市', 'MARKET',     '', '合体玄界', '玄合坛市', 16, 132, '{"minRealm":"INTEGRATION"}', '合体修士的坊市枢纽，连通诸界，法则材料云集。', 640, 1, 1, 3, NULL)
ON DUPLICATE KEY UPDATE name=VALUES(name), region_id=VALUES(region_id), node_type=VALUES(node_type), continent_name=VALUES(continent_name), zone_name=VALUES(zone_name), danger_level=VALUES(danger_level), spirit_density=VALUES(spirit_density), unlock_rule_json=VALUES(unlock_rule_json), description=VALUES(description), sort_order=VALUES(sort_order), enabled=VALUES(enabled), has_teleport=VALUES(has_teleport), capabilities=VALUES(capabilities), archetype_code=VALUES(archetype_code);

INSERT INTO map_node_resource_tag (id, map_node_id, tag, ordinal) VALUES
  (5510000000016419, 16419, '合体灵莲', 1), (5510000000016420, 16419, '玄合星砂', 2),
  (5510000000016429, 16420, '法则结晶', 1),
  (5510000000016439, 16421, '玄合道果', 1), (5510000000016440, 16421, '玄合星砂', 2)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO map_node_encounter_tag (id, map_node_id, tag, ordinal) VALUES
  (5520000000016419, 16419, '灵田法傀', 1),
  (5520000000016429, 16420, '深渊法兽', 1),
  (5520000000016439, 16421, '祖墟道魂', 1)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled) VALUES
  (71500000000016419, 'SIG_IN_LOTUS', 16419, '玄合采莲', 'GATHER',
   '灵田中一株合体灵莲法则环绕，似与你的道身共鸣。',
   '[{"code":"PICK","risk":12,"label":"凝神采莲","reward":{"exp":3600,"items":[{"code":"IN_SPIRIT_LOTUS","quantity":2}]}},{"code":"MERGE","risk":0,"label":"合道感悟","reward":{"exp":4800}}]',
   'ANY', 20, 1),
  (71500000000016429, 'SIG_IN_LAW_CRYSTAL', 16420, '深渊取晶', 'RISK',
   '法则深渊中一枚法则结晶悬浮，崩沉乱流环绕，强取或被绞碎。',
   '[{"code":"SEIZE","risk":40,"label":"破乱流取晶","reward":{"exp":6400,"items":[{"code":"IN_LAW_CRYSTAL","quantity":2}],"spiritStone":2400}},{"code":"STEADY","risk":12,"label":"稳妥开采","reward":{"exp":3200,"items":[{"code":"IN_LAW_CRYSTAL","quantity":1}]}}]',
   'DEEP', 18, 1),
  (71500000000016439, 'SIG_IN_DAO_FRUIT', 16421, '祖墟请果', 'GATHER',
   '祖墟中心一枚玄合道果缓缓垂落，合道先祖残念守护其侧。',
   '[{"code":"TAKE","risk":20,"label":"小心请果","reward":{"exp":6000,"items":[{"code":"IN_DAO_FRUIT","quantity":1},{"code":"IN_VOID_SAND","quantity":2}]}},{"code":"COMPREHEND","risk":0,"label":"参悟祖墟","reward":{"exp":4000}}]',
   'MID', 18, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), event_type=VALUES(event_type), description=VALUES(description), choices_json=VALUES(choices_json), depth_band=VALUES(depth_band), weight=VALUES(weight), enabled=VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (68011, 'IN_SPIRIT_LOTUS', '合体灵莲', 'MATERIAL', 'RARE',      'INTEGRATION', '承法则而生的灵莲，合体炼丹主料。', 1),
  (68012, 'IN_VOID_SAND',    '玄合星砂', 'MATERIAL', 'RARE',      'INTEGRATION', '玄合法则凝成的细砂，合体制符与炼丹辅料。', 1),
  (68013, 'IN_LAW_CRYSTAL',  '法则结晶', 'MATERIAL', 'EPIC',      'INTEGRATION', '法则深渊凝成的结晶，合体炼器主料。', 1),
  (68014, 'IN_DAO_FRUIT',    '玄合道果', 'MATERIAL', 'LEGENDARY', 'INTEGRATION', '合道先祖遗留的道果，合体破境与顶级炼制关键材料。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO drop_rule (id, owner_type, owner_id, owner_code, name, drop_mode, drop_channel, roll_count_min, roll_count_max, priority, enabled) VALUES
  (6600000000016419, 'MAP_NODE', 16419, 'IN_LOTUS_FIELD_NODE', '玄合灵田采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016420, 'MAP_NODE', 16420, 'IN_LAW_ABYSS_NODE',   '法则深渊采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016421, 'MAP_NODE', 16421, 'IN_DAO_RUINS_NODE',   '合道祖墟采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), drop_mode=VALUES(drop_mode), drop_channel=VALUES(drop_channel), enabled=VALUES(enabled);

INSERT INTO drop_rule_item (id, drop_rule_id, target_type, target_id, target_code, probability, weight, quantity_min, quantity_max, enabled) VALUES
  (6700000000016419, 6600000000016419, 'ITEM', 68011, 'IN_SPIRIT_LOTUS', NULL, 100, 1, 2, 1),
  (6700000000016420, 6600000000016419, 'ITEM', 68012, 'IN_VOID_SAND',    NULL, 70,  1, 2, 1),
  (6700000000016429, 6600000000016420, 'ITEM', 68013, 'IN_LAW_CRYSTAL',  NULL, 100, 1, 2, 1),
  (6700000000016439, 6600000000016421, 'ITEM', 68014, 'IN_DAO_FRUIT',    NULL, 60,  1, 1, 1),
  (6700000000016440, 6600000000016421, 'ITEM', 68012, 'IN_VOID_SAND',    NULL, 80,  1, 2, 1)
ON DUPLICATE KEY UPDATE target_code=VALUES(target_code), weight=VALUES(weight), quantity_min=VALUES(quantity_min), quantity_max=VALUES(quantity_max), enabled=VALUES(enabled);

INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled) VALUES
  (15321, 16418, 16422, 'FLYING', 90, 800, 'INTEGRATION', '{"minRealm":"INTEGRATION"}', 1),
  (15322, 16422, 16418, 'FLYING', 90, 800, 'INTEGRATION', '{"minRealm":"INTEGRATION"}', 1),
  (15323, 16422, 16419, 'FLYING', 30, 120, 'INTEGRATION', '{"default":true}', 1),
  (15324, 16419, 16422, 'FLYING', 30, 120, 'INTEGRATION', '{"default":true}', 1),
  (15325, 16422, 16420, 'FLYING', 35, 130, 'INTEGRATION', '{"default":true}', 1),
  (15326, 16420, 16422, 'FLYING', 35, 130, 'INTEGRATION', '{"default":true}', 1),
  (15327, 16422, 16421, 'FLYING', 40, 140, 'INTEGRATION', '{"default":true}', 1),
  (15328, 16421, 16422, 'FLYING', 40, 140, 'INTEGRATION', '{"default":true}', 1)
ON DUPLICATE KEY UPDATE from_node_id=VALUES(from_node_id), to_node_id=VALUES(to_node_id), travel_seconds=VALUES(travel_seconds), spirit_stone_cost=VALUES(spirit_stone_cost), min_realm=VALUES(min_realm), enabled=VALUES(enabled);
