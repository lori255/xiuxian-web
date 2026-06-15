-- Phase 5 · 渡劫纵切 Task1：渡劫雷界 + 节点 + 标签 + 探幽事件 + 材料 + 采集闭环 + 接入路线（复用大乘 V140）。
-- ID：region 2508；node 16427-16430；material 72011-72014（渡劫内容段 72000-73999 无占位丹冲突）。
-- 注：渡劫"真天劫"特殊玩法(主路线图§13.3)为从0起的新系统，本纵切按常规五维处理；真天劫若做须独立子计划。

INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order) VALUES
  (2508, 'TRIBULATION_CONTINENT', NULL, '渡劫雷界', 'CONTINENT', 'CONTINENT', 'TRIBULATION', 4.50, 21, '直面天劫之地，渡劫雷田、天劫深渊与劫余道墟交错，雷霆涤荡道果。', 660)
ON DUPLICATE KEY UPDATE name=VALUES(name), min_realm=VALUES(min_realm), cultivation_rate=VALUES(cultivation_rate), risk_level=VALUES(risk_level), description=VALUES(description), sort_order=VALUES(sort_order);

INSERT INTO map_node (id, code, region_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, unlock_rule_json, description, sort_order, enabled, has_teleport, capabilities, archetype_code) VALUES
  (16427, 'TR_TRIB_FIELD_NODE', 2508, '渡劫雷田', 'HERB_FIELD', '', '渡劫雷界', '渡劫雷田', 27, 200, '{"minRealm":"TRIBULATION"}', '雷霆灌注的雷田，渡劫雷草与渡劫星砂滋长。', 661, 1, 0, 3, 'STEADY'),
  (16428, 'TR_TRIB_ABYSS_NODE', 2508, '天劫深渊', 'MINE',       '', '渡劫雷界', '天劫深渊', 28, 204, '{"minRealm":"TRIBULATION"}', '天劫余威沉积的深渊，凝有雷劫结晶。', 662, 1, 0, 3, 'JACKPOT'),
  (16429, 'TR_DAO_RUINS_NODE',  2508, '劫余道墟', 'RUINS',      '', '渡劫雷界', '劫余道墟', 29, 208, '{"minRealm":"TRIBULATION"}', '历劫先修遗留的道墟，渡劫道果沉眠其中。', 663, 1, 0, 3, 'SET_COLLECT'),
  (16430, 'TR_TRIB_MARKET_NODE',2508, '渡劫坛市', 'MARKET',     '', '渡劫雷界', '渡劫坛市', 20, 164, '{"minRealm":"TRIBULATION"}', '渡劫修士的坊市枢纽，连通诸劫界，渡劫材料云集。', 660, 1, 1, 3, NULL)
ON DUPLICATE KEY UPDATE name=VALUES(name), region_id=VALUES(region_id), node_type=VALUES(node_type), continent_name=VALUES(continent_name), zone_name=VALUES(zone_name), danger_level=VALUES(danger_level), spirit_density=VALUES(spirit_density), unlock_rule_json=VALUES(unlock_rule_json), description=VALUES(description), sort_order=VALUES(sort_order), enabled=VALUES(enabled), has_teleport=VALUES(has_teleport), capabilities=VALUES(capabilities), archetype_code=VALUES(archetype_code);

INSERT INTO map_node_resource_tag (id, map_node_id, tag, ordinal) VALUES
  (5510000000016427, 16427, '渡劫雷草', 1), (5510000000016428, 16427, '渡劫星砂', 2),
  (5510000000016437, 16428, '雷劫结晶', 1),
  (5510000000016447, 16429, '渡劫道果', 1), (5510000000016448, 16429, '渡劫星砂', 2)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO map_node_encounter_tag (id, map_node_id, tag, ordinal) VALUES
  (5520000000016427, 16427, '雷田劫傀', 1),
  (5520000000016437, 16428, '深渊劫兽', 1),
  (5520000000016447, 16429, '道墟劫魂', 1)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled) VALUES
  (71500000000016427, 'SIG_TR_TRIB_GRASS', 16427, '雷田采劫', 'GATHER',
   '雷田中一株渡劫雷草雷霆缠绕，似在试探你的道果。',
   '[{"code":"PICK","risk":16,"label":"凝神采劫","reward":{"exp":14400,"items":[{"code":"TR_TRIB_GRASS","quantity":2}]}},{"code":"TEMPER","risk":0,"label":"以雷淬体","reward":{"exp":19200}}]',
   'ANY', 20, 1),
  (71500000000016437, 'SIG_TR_TRIB_CRYSTAL', 16428, '深渊取晶', 'RISK',
   '天劫深渊中一枚雷劫结晶悬浮，劫雷乱流环绕，强取或被劈碎。',
   '[{"code":"SEIZE","risk":44,"label":"破劫雷取晶","reward":{"exp":25600,"items":[{"code":"TR_TRIB_CRYSTAL","quantity":2}],"spiritStone":9600}},{"code":"STEADY","risk":16,"label":"稳妥开采","reward":{"exp":12800,"items":[{"code":"TR_TRIB_CRYSTAL","quantity":1}]}}]',
   'DEEP', 18, 1),
  (71500000000016447, 'SIG_TR_DAO_FRUIT', 16429, '道墟请果', 'GATHER',
   '道墟中心一枚渡劫道果垂落，历劫先修残念守护其侧。',
   '[{"code":"TAKE","risk":24,"label":"小心请果","reward":{"exp":24000,"items":[{"code":"TR_DAO_FRUIT","quantity":1},{"code":"TR_VOID_SAND","quantity":2}]}},{"code":"TEMPER","risk":0,"label":"参悟道墟","reward":{"exp":16000}}]',
   'MID', 18, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), event_type=VALUES(event_type), description=VALUES(description), choices_json=VALUES(choices_json), depth_band=VALUES(depth_band), weight=VALUES(weight), enabled=VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (72011, 'TR_TRIB_GRASS',   '渡劫雷草', 'MATERIAL', 'RARE',      'TRIBULATION', '承劫雷而生的雷草，渡劫炼丹主料。', 1),
  (72012, 'TR_VOID_SAND',    '渡劫星砂', 'MATERIAL', 'RARE',      'TRIBULATION', '劫雷凝成的细砂，渡劫制符与炼丹辅料。', 1),
  (72013, 'TR_TRIB_CRYSTAL', '雷劫结晶', 'MATERIAL', 'EPIC',      'TRIBULATION', '天劫深渊凝成的结晶，渡劫炼器主料。', 1),
  (72014, 'TR_DAO_FRUIT',    '渡劫道果', 'MATERIAL', 'LEGENDARY', 'TRIBULATION', '历劫先修遗留的道果，渡劫破境与顶级炼制关键材料。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO drop_rule (id, owner_type, owner_id, owner_code, name, drop_mode, drop_channel, roll_count_min, roll_count_max, priority, enabled) VALUES
  (6600000000016427, 'MAP_NODE', 16427, 'TR_TRIB_FIELD_NODE', '渡劫雷田采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016428, 'MAP_NODE', 16428, 'TR_TRIB_ABYSS_NODE', '天劫深渊采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016429, 'MAP_NODE', 16429, 'TR_DAO_RUINS_NODE',  '劫余道墟采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), drop_mode=VALUES(drop_mode), drop_channel=VALUES(drop_channel), enabled=VALUES(enabled);

INSERT INTO drop_rule_item (id, drop_rule_id, target_type, target_id, target_code, probability, weight, quantity_min, quantity_max, enabled) VALUES
  (6700000000016427, 6600000000016427, 'ITEM', 72011, 'TR_TRIB_GRASS',   NULL, 100, 1, 2, 1),
  (6700000000016428, 6600000000016427, 'ITEM', 72012, 'TR_VOID_SAND',    NULL, 70,  1, 2, 1),
  (6700000000016437, 6600000000016428, 'ITEM', 72013, 'TR_TRIB_CRYSTAL', NULL, 100, 1, 2, 1),
  (6700000000016447, 6600000000016429, 'ITEM', 72014, 'TR_DAO_FRUIT',    NULL, 60,  1, 1, 1),
  (6700000000016448, 6600000000016429, 'ITEM', 72012, 'TR_VOID_SAND',    NULL, 80,  1, 2, 1)
ON DUPLICATE KEY UPDATE target_code=VALUES(target_code), weight=VALUES(weight), quantity_min=VALUES(quantity_min), quantity_max=VALUES(quantity_max), enabled=VALUES(enabled);

INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled) VALUES
  (15341, 16426, 16430, 'FLYING', 90, 3200, 'TRIBULATION', '{"minRealm":"TRIBULATION"}', 1),
  (15342, 16430, 16426, 'FLYING', 90, 3200, 'TRIBULATION', '{"minRealm":"TRIBULATION"}', 1),
  (15343, 16430, 16427, 'FLYING', 30, 320, 'TRIBULATION', '{"default":true}', 1),
  (15344, 16427, 16430, 'FLYING', 30, 320, 'TRIBULATION', '{"default":true}', 1),
  (15345, 16430, 16428, 'FLYING', 35, 360, 'TRIBULATION', '{"default":true}', 1),
  (15346, 16428, 16430, 'FLYING', 35, 360, 'TRIBULATION', '{"default":true}', 1),
  (15347, 16430, 16429, 'FLYING', 40, 400, 'TRIBULATION', '{"default":true}', 1),
  (15348, 16429, 16430, 'FLYING', 40, 400, 'TRIBULATION', '{"default":true}', 1)
ON DUPLICATE KEY UPDATE from_node_id=VALUES(from_node_id), to_node_id=VALUES(to_node_id), travel_seconds=VALUES(travel_seconds), spirit_stone_cost=VALUES(spirit_stone_cost), min_realm=VALUES(min_realm), enabled=VALUES(enabled);
