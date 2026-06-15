-- Phase 4 · 大乘纵切 Task1：大乘圣界 + 节点 + 标签 + 探幽事件 + 材料 + 采集闭环 + 接入路线（复用合体 V136）。
-- ID：region 2507；node 16423-16426；material 70011-70014（大乘内容段 70000-71999 无占位丹冲突）。

INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order) VALUES
  (2507, 'MAHAYANA_CONTINENT', NULL, '大乘圣界', 'CONTINENT', 'CONTINENT', 'MAHAYANA', 4.20, 19, '大乘圆满之地，证道圣坛、寂灭秘渊与大乘祖墟交错，一念可崩山填海。', 650)
ON DUPLICATE KEY UPDATE name=VALUES(name), min_realm=VALUES(min_realm), cultivation_rate=VALUES(cultivation_rate), risk_level=VALUES(risk_level), description=VALUES(description), sort_order=VALUES(sort_order);

INSERT INTO map_node (id, code, region_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, unlock_rule_json, description, sort_order, enabled, has_teleport, capabilities, archetype_code) VALUES
  (16423, 'MA_SAINT_FIELD_NODE', 2507, '证道圣田', 'HERB_FIELD', '', '大乘圣界', '证道圣田', 24, 180, '{"minRealm":"MAHAYANA"}', '证道之力灌注的圣田，大乘圣草与大乘星砂滋长。', 651, 1, 0, 3, 'STEADY'),
  (16424, 'MA_VOID_ABYSS_NODE',  2507, '寂灭秘渊', 'MINE',       '', '大乘圣界', '寂灭秘渊', 25, 184, '{"minRealm":"MAHAYANA"}', '寂灭法则沉积的秘渊，凝有证道圣晶。', 652, 1, 0, 3, 'JACKPOT'),
  (16425, 'MA_DAO_RUINS_NODE',   2507, '大乘祖墟', 'RUINS',      '', '大乘圣界', '大乘祖墟', 26, 188, '{"minRealm":"MAHAYANA"}', '大乘先圣遗留的祖墟，大乘道果沉眠其中。', 653, 1, 0, 3, 'SET_COLLECT'),
  (16426, 'MA_SAINT_MARKET_NODE',2507, '大乘坛市', 'MARKET',     '', '大乘圣界', '大乘坛市', 18, 148, '{"minRealm":"MAHAYANA"}', '大乘修士的坊市枢纽，连通诸圣界，证道材料云集。', 650, 1, 1, 3, NULL)
ON DUPLICATE KEY UPDATE name=VALUES(name), region_id=VALUES(region_id), node_type=VALUES(node_type), continent_name=VALUES(continent_name), zone_name=VALUES(zone_name), danger_level=VALUES(danger_level), spirit_density=VALUES(spirit_density), unlock_rule_json=VALUES(unlock_rule_json), description=VALUES(description), sort_order=VALUES(sort_order), enabled=VALUES(enabled), has_teleport=VALUES(has_teleport), capabilities=VALUES(capabilities), archetype_code=VALUES(archetype_code);

INSERT INTO map_node_resource_tag (id, map_node_id, tag, ordinal) VALUES
  (5510000000016423, 16423, '大乘圣草', 1), (5510000000016424, 16423, '大乘星砂', 2),
  (5510000000016433, 16424, '证道圣晶', 1),
  (5510000000016443, 16425, '大乘道果', 1), (5510000000016444, 16425, '大乘星砂', 2)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO map_node_encounter_tag (id, map_node_id, tag, ordinal) VALUES
  (5520000000016423, 16423, '圣田法傀', 1),
  (5520000000016433, 16424, '秘渊圣兽', 1),
  (5520000000016443, 16425, '祖墟圣魂', 1)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled) VALUES
  (71500000000016423, 'SIG_MA_SAINT_GRASS', 16423, '证道采圣', 'GATHER',
   '圣田中一株大乘圣草证道之力环绕，似与你的圣身共鸣。',
   '[{"code":"PICK","risk":14,"label":"凝神采圣","reward":{"exp":7200,"items":[{"code":"MA_SAINT_GRASS","quantity":2}]}},{"code":"PROVE","risk":0,"label":"证道感悟","reward":{"exp":9600}}]',
   'ANY', 20, 1),
  (71500000000016433, 'SIG_MA_SAINT_CRYSTAL', 16424, '秘渊取晶', 'RISK',
   '寂灭秘渊中一枚证道圣晶悬浮，寂灭乱流环绕，强取或被湮灭。',
   '[{"code":"SEIZE","risk":42,"label":"破乱流取晶","reward":{"exp":12800,"items":[{"code":"MA_SAINT_CRYSTAL","quantity":2}],"spiritStone":4800}},{"code":"STEADY","risk":14,"label":"稳妥开采","reward":{"exp":6400,"items":[{"code":"MA_SAINT_CRYSTAL","quantity":1}]}}]',
   'DEEP', 18, 1),
  (71500000000016443, 'SIG_MA_DAO_FRUIT', 16425, '祖墟请果', 'GATHER',
   '祖墟中心一枚大乘道果垂落，大乘先圣残念守护其侧。',
   '[{"code":"TAKE","risk":22,"label":"小心请果","reward":{"exp":12000,"items":[{"code":"MA_DAO_FRUIT","quantity":1},{"code":"MA_VOID_SAND","quantity":2}]}},{"code":"PROVE","risk":0,"label":"参悟祖墟","reward":{"exp":8000}}]',
   'MID', 18, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), event_type=VALUES(event_type), description=VALUES(description), choices_json=VALUES(choices_json), depth_band=VALUES(depth_band), weight=VALUES(weight), enabled=VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (70011, 'MA_SAINT_GRASS',  '大乘圣草', 'MATERIAL', 'RARE',      'MAHAYANA', '承证道之力而生的圣草，大乘炼丹主料。', 1),
  (70012, 'MA_VOID_SAND',    '大乘星砂', 'MATERIAL', 'RARE',      'MAHAYANA', '大乘法则凝成的细砂，大乘制符与炼丹辅料。', 1),
  (70013, 'MA_SAINT_CRYSTAL','证道圣晶', 'MATERIAL', 'EPIC',      'MAHAYANA', '寂灭秘渊凝成的圣晶，大乘炼器主料。', 1),
  (70014, 'MA_DAO_FRUIT',    '大乘道果', 'MATERIAL', 'LEGENDARY', 'MAHAYANA', '大乘先圣遗留的道果，大乘破境与顶级炼制关键材料。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

INSERT INTO drop_rule (id, owner_type, owner_id, owner_code, name, drop_mode, drop_channel, roll_count_min, roll_count_max, priority, enabled) VALUES
  (6600000000016423, 'MAP_NODE', 16423, 'MA_SAINT_FIELD_NODE', '证道圣田采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016424, 'MAP_NODE', 16424, 'MA_VOID_ABYSS_NODE',  '寂灭秘渊采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016425, 'MAP_NODE', 16425, 'MA_DAO_RUINS_NODE',   '大乘祖墟采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), drop_mode=VALUES(drop_mode), drop_channel=VALUES(drop_channel), enabled=VALUES(enabled);

INSERT INTO drop_rule_item (id, drop_rule_id, target_type, target_id, target_code, probability, weight, quantity_min, quantity_max, enabled) VALUES
  (6700000000016423, 6600000000016423, 'ITEM', 70011, 'MA_SAINT_GRASS',  NULL, 100, 1, 2, 1),
  (6700000000016424, 6600000000016423, 'ITEM', 70012, 'MA_VOID_SAND',    NULL, 70,  1, 2, 1),
  (6700000000016433, 6600000000016424, 'ITEM', 70013, 'MA_SAINT_CRYSTAL',NULL, 100, 1, 2, 1),
  (6700000000016443, 6600000000016425, 'ITEM', 70014, 'MA_DAO_FRUIT',    NULL, 60,  1, 1, 1),
  (6700000000016444, 6600000000016425, 'ITEM', 70012, 'MA_VOID_SAND',    NULL, 80,  1, 2, 1)
ON DUPLICATE KEY UPDATE target_code=VALUES(target_code), weight=VALUES(weight), quantity_min=VALUES(quantity_min), quantity_max=VALUES(quantity_max), enabled=VALUES(enabled);

INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled) VALUES
  (15331, 16422, 16426, 'FLYING', 90, 1600, 'MAHAYANA', '{"minRealm":"MAHAYANA"}', 1),
  (15332, 16426, 16422, 'FLYING', 90, 1600, 'MAHAYANA', '{"minRealm":"MAHAYANA"}', 1),
  (15333, 16426, 16423, 'FLYING', 30, 200, 'MAHAYANA', '{"default":true}', 1),
  (15334, 16423, 16426, 'FLYING', 30, 200, 'MAHAYANA', '{"default":true}', 1),
  (15335, 16426, 16424, 'FLYING', 35, 220, 'MAHAYANA', '{"default":true}', 1),
  (15336, 16424, 16426, 'FLYING', 35, 220, 'MAHAYANA', '{"default":true}', 1),
  (15337, 16426, 16425, 'FLYING', 40, 240, 'MAHAYANA', '{"default":true}', 1),
  (15338, 16425, 16426, 'FLYING', 40, 240, 'MAHAYANA', '{"default":true}', 1)
ON DUPLICATE KEY UPDATE from_node_id=VALUES(from_node_id), to_node_id=VALUES(to_node_id), travel_seconds=VALUES(travel_seconds), spirit_stone_cost=VALUES(spirit_stone_cost), min_realm=VALUES(min_realm), enabled=VALUES(enabled);
