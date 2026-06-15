-- Phase 6 · 飞升纵切 Task1：飞升仙界 + 节点 + 标签 + 探幽事件 + 材料 + 采集闭环 + 接入路线（复用渡劫 V144）。
-- ID：region 2509；node 16431-16434；material 74011-74014（飞升内容段 74000-75999 无占位丹冲突）。
-- 飞升为顶境界，无更高突破。顶点可持续循环(§13.4)为更大特性，本纵切交付五维内容，循环作为后续决策项。

INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order) VALUES
  (2509, 'ASCENSION_CONTINENT', NULL, '飞升仙界', 'CONTINENT', 'CONTINENT', 'ASCENSION', 4.80, 23, '白日飞升之地，登仙仙田、超脱秘渊与飞升祖墟交错，仙光垂落超脱此界。', 670)
ON DUPLICATE KEY UPDATE name=VALUES(name), min_realm=VALUES(min_realm), cultivation_rate=VALUES(cultivation_rate), risk_level=VALUES(risk_level), description=VALUES(description), sort_order=VALUES(sort_order);

INSERT INTO map_node (id, code, region_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, unlock_rule_json, description, sort_order, enabled, has_teleport, capabilities, archetype_code) VALUES
  (16431, 'AS_IMMORTAL_FIELD_NODE', 2509, '登仙仙田', 'HERB_FIELD', '', '飞升仙界', '登仙仙田', 30, 220, '{"minRealm":"ASCENSION"}', '仙光灌注的仙田，飞升仙草与飞升星砂滋长。', 671, 1, 0, 3, 'STEADY'),
  (16432, 'AS_VOID_ABYSS_NODE',     2509, '超脱秘渊', 'MINE',       '', '飞升仙界', '超脱秘渊', 31, 224, '{"minRealm":"ASCENSION"}', '超脱法则沉积的秘渊，凝有仙劫结晶。', 672, 1, 0, 3, 'JACKPOT'),
  (16433, 'AS_DAO_RUINS_NODE',      2509, '飞升祖墟', 'RUINS',      '', '飞升仙界', '飞升祖墟', 32, 228, '{"minRealm":"ASCENSION"}', '飞升先仙遗留的祖墟，飞升道果沉眠其中。', 673, 1, 0, 3, 'SET_COLLECT'),
  (16434, 'AS_IMMORTAL_MARKET_NODE',2509, '飞升坛市', 'MARKET',     '', '飞升仙界', '飞升坛市', 22, 180, '{"minRealm":"ASCENSION"}', '飞升修士的坊市枢纽，连通诸仙界，飞升材料云集。', 670, 1, 1, 3, NULL)
ON DUPLICATE KEY UPDATE name=VALUES(name), region_id=VALUES(region_id), node_type=VALUES(node_type), continent_name=VALUES(continent_name), zone_name=VALUES(zone_name), danger_level=VALUES(danger_level), spirit_density=VALUES(spirit_density), unlock_rule_json=VALUES(unlock_rule_json), description=VALUES(description), sort_order=VALUES(sort_order), enabled=VALUES(enabled), has_teleport=VALUES(has_teleport), capabilities=VALUES(capabilities), archetype_code=VALUES(archetype_code);

INSERT INTO map_node_resource_tag (id, map_node_id, tag, ordinal) VALUES
  (5510000000016461, 16431, '飞升仙草', 1), (5510000000016462, 16431, '飞升星砂', 2),
  (5510000000016441, 16432, '仙劫结晶', 1),
  (5510000000016451, 16433, '飞升道果', 1), (5510000000016452, 16433, '飞升星砂', 2)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO map_node_encounter_tag (id, map_node_id, tag, ordinal) VALUES
  (5520000000016461, 16431, '仙田仙傀', 1),
  (5520000000016441, 16432, '秘渊仙兽', 1),
  (5520000000016451, 16433, '祖墟仙魂', 1)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled) VALUES
  (71500000000016461, 'SIG_AS_IMMORTAL_GRASS', 16431, '登仙采仙', 'GATHER',
   '仙田中一株飞升仙草仙光环绕，似在指引你超脱此界。',
   '[{"code":"PICK","risk":18,"label":"凝神采仙","reward":{"exp":28800,"items":[{"code":"AS_IMMORTAL_GRASS","quantity":2}]}},{"code":"ASCEND","risk":0,"label":"沐仙光悟道","reward":{"exp":38400}}]',
   'ANY', 20, 1),
  (71500000000016441, 'SIG_AS_IMMORTAL_CRYSTAL', 16432, '秘渊取晶', 'RISK',
   '超脱秘渊中一枚仙劫结晶悬浮，超脱乱流环绕，强取或被超度。',
   '[{"code":"SEIZE","risk":46,"label":"破乱流取晶","reward":{"exp":51200,"items":[{"code":"AS_IMMORTAL_CRYSTAL","quantity":2}],"spiritStone":19200}},{"code":"STEADY","risk":18,"label":"稳妥开采","reward":{"exp":25600,"items":[{"code":"AS_IMMORTAL_CRYSTAL","quantity":1}]}}]',
   'DEEP', 18, 1),
  (71500000000016451, 'SIG_AS_DAO_FRUIT', 16433, '祖墟请果', 'GATHER',
   '祖墟中心一枚飞升道果垂落，飞升先仙残念守护其侧。',
   '[{"code":"TAKE","risk":26,"label":"小心请果","reward":{"exp":48000,"items":[{"code":"AS_DAO_FRUIT","quantity":1},{"code":"AS_VOID_SAND","quantity":2}]}},{"code":"ASCEND","risk":0,"label":"参悟祖墟","reward":{"exp":32000}}]',
   'MID', 18, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), event_type=VALUES(event_type), description=VALUES(description), choices_json=VALUES(choices_json), depth_band=VALUES(depth_band), weight=VALUES(weight), enabled=VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (74011, 'AS_IMMORTAL_GRASS',  '飞升仙草', 'MATERIAL', 'RARE',      'ASCENSION', '承仙光而生的仙草，飞升炼丹主料。', 1),
  (74012, 'AS_VOID_SAND',       '飞升星砂', 'MATERIAL', 'RARE',      'ASCENSION', '仙光凝成的细砂，飞升制符与炼丹辅料。', 1),
  (74013, 'AS_IMMORTAL_CRYSTAL','仙劫结晶', 'MATERIAL', 'EPIC',      'ASCENSION', '超脱秘渊凝成的结晶，飞升炼器主料。', 1),
  (74014, 'AS_DAO_FRUIT',       '飞升道果', 'MATERIAL', 'LEGENDARY', 'ASCENSION', '飞升先仙遗留的道果，飞升顶级炼制关键材料。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO drop_rule (id, owner_type, owner_id, owner_code, name, drop_mode, drop_channel, roll_count_min, roll_count_max, priority, enabled) VALUES
  (6600000000016431, 'MAP_NODE', 16431, 'AS_IMMORTAL_FIELD_NODE', '登仙仙田采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016432, 'MAP_NODE', 16432, 'AS_VOID_ABYSS_NODE',     '超脱秘渊采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016433, 'MAP_NODE', 16433, 'AS_DAO_RUINS_NODE',      '飞升祖墟采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), drop_mode=VALUES(drop_mode), drop_channel=VALUES(drop_channel), enabled=VALUES(enabled);

INSERT INTO drop_rule_item (id, drop_rule_id, target_type, target_id, target_code, probability, weight, quantity_min, quantity_max, enabled) VALUES
  (6700000000016461, 6600000000016431, 'ITEM', 74011, 'AS_IMMORTAL_GRASS',   NULL, 100, 1, 2, 1),
  (6700000000016462, 6600000000016431, 'ITEM', 74012, 'AS_VOID_SAND',        NULL, 70,  1, 2, 1),
  (6700000000016441, 6600000000016432, 'ITEM', 74013, 'AS_IMMORTAL_CRYSTAL', NULL, 100, 1, 2, 1),
  (6700000000016451, 6600000000016433, 'ITEM', 74014, 'AS_DAO_FRUIT',        NULL, 60,  1, 1, 1),
  (6700000000016452, 6600000000016433, 'ITEM', 74012, 'AS_VOID_SAND',        NULL, 80,  1, 2, 1)
ON DUPLICATE KEY UPDATE target_code=VALUES(target_code), weight=VALUES(weight), quantity_min=VALUES(quantity_min), quantity_max=VALUES(quantity_max), enabled=VALUES(enabled);

INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled) VALUES
  (15351, 16430, 16434, 'FLYING', 90, 6400, 'ASCENSION', '{"minRealm":"ASCENSION"}', 1),
  (15352, 16434, 16430, 'FLYING', 90, 6400, 'ASCENSION', '{"minRealm":"ASCENSION"}', 1),
  (15353, 16434, 16431, 'FLYING', 30, 500, 'ASCENSION', '{"default":true}', 1),
  (15354, 16431, 16434, 'FLYING', 30, 500, 'ASCENSION', '{"default":true}', 1),
  (15355, 16434, 16432, 'FLYING', 35, 560, 'ASCENSION', '{"default":true}', 1),
  (15356, 16432, 16434, 'FLYING', 35, 560, 'ASCENSION', '{"default":true}', 1),
  (15357, 16434, 16433, 'FLYING', 40, 600, 'ASCENSION', '{"default":true}', 1),
  (15358, 16433, 16434, 'FLYING', 40, 600, 'ASCENSION', '{"default":true}', 1)
ON DUPLICATE KEY UPDATE from_node_id=VALUES(from_node_id), to_node_id=VALUES(to_node_id), travel_seconds=VALUES(travel_seconds), spirit_stone_cost=VALUES(spirit_stone_cost), min_realm=VALUES(min_realm), enabled=VALUES(enabled);
