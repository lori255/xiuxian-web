-- 后期内容大扩展 Phase 1 · 化神纵切 Task1：化神大洲 + 地图节点 + 资源/遭遇标签 + 探幽签名事件 + 材料 + 采集闭环 + 接入路线。
-- 列结构以线上探针为准。幂等：ON DUPLICATE KEY UPDATE。
-- ID 段：region 2504；node 16411-16414；material item 64001-64004；delve_event 71500..；drop_rule 6600..16411x。

-- ============ 1) 大洲 ============
INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order)
VALUES
  (2504, 'SOUL_FORMATION_CONTINENT', NULL, '法天界', 'CONTINENT', 'CONTINENT', 'SOUL_FORMATION', 3.30, 13, '化神修士证道之地，法纹山岭、虚空矿脉与登仙遗墟汇聚，神识可外放化形。', 620)
ON DUPLICATE KEY UPDATE name=VALUES(name), min_realm=VALUES(min_realm), cultivation_rate=VALUES(cultivation_rate), risk_level=VALUES(risk_level), description=VALUES(description), sort_order=VALUES(sort_order);

-- ============ 2) 节点（3 探幽节点 + 1 市集枢纽）============
INSERT INTO map_node (id, code, region_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, unlock_rule_json, description, sort_order, enabled, has_teleport, capabilities, archetype_code)
VALUES
  (16411, 'SF_DHARMA_RIDGE_NODE', 2504, '法纹灵岭', 'HERB_FIELD', '', '法天界', '法纹山岭', 15, 120, '{"minRealm":"SOUL_FORMATION"}', '法纹流转的灵岭，神识灵草与虚空符砂在此滋长。', 621, 1, 0, 3, 'STEADY'),
  (16412, 'SF_VOID_MINE_NODE',    2504, '虚空矿脉', 'MINE',       '', '法天界', '虚空矿脉', 16, 124, '{"minRealm":"SOUL_FORMATION"}', '深嵌法则碎屑的矿脉，蕴含淬炼化神法器的法纹碎片。', 622, 1, 0, 3, 'JACKPOT'),
  (16413, 'SF_ASCENT_RUINS_NODE', 2504, '登仙遗墟', 'RUINS',      '', '法天界', '登仙遗墟', 17, 128, '{"minRealm":"SOUL_FORMATION"}', '上古飞升者遗留的残墟，登仙核与道韵碎片散落其间。', 623, 1, 0, 3, 'SET_COLLECT'),
  (16414, 'SF_FORUM_MARKET_NODE', 2504, '法天坛市', 'MARKET',     '', '法天界', '法天坛市', 12, 100, '{"minRealm":"SOUL_FORMATION"}', '化神修士的顶级坊市枢纽，连通诸洲，符篆仙石云集。', 620, 1, 1, 3, NULL)
ON DUPLICATE KEY UPDATE name=VALUES(name), region_id=VALUES(region_id), node_type=VALUES(node_type), continent_name=VALUES(continent_name), zone_name=VALUES(zone_name), danger_level=VALUES(danger_level), spirit_density=VALUES(spirit_density), unlock_rule_json=VALUES(unlock_rule_json), description=VALUES(description), sort_order=VALUES(sort_order), enabled=VALUES(enabled), has_teleport=VALUES(has_teleport), capabilities=VALUES(capabilities), archetype_code=VALUES(archetype_code);

-- ============ 3) 资源/遭遇标签 ============
INSERT INTO map_node_resource_tag (id, map_node_id, tag, ordinal) VALUES
  (5510000000016411, 16411, '神识灵草', 1), (5510000000016412, 16411, '虚空符砂', 2),
  (5510000000016421, 16412, '法纹碎片', 1),
  (5510000000016431, 16413, '登仙核', 1), (5510000000016432, 16413, '道韵碎片', 2)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

INSERT INTO map_node_encounter_tag (id, map_node_id, tag, ordinal) VALUES
  (5520000000016411, 16411, '法纹守卫', 1),
  (5520000000016421, 16412, '矿脉凶兽', 1),
  (5520000000016431, 16413, '遗墟魂魄', 1)
ON DUPLICATE KEY UPDATE tag=VALUES(tag), ordinal=VALUES(ordinal);

-- ============ 4) 探幽签名事件（每探幽节点 ≥1，DelveEventCoverageTest 强制）============
INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled) VALUES
  (71500000000016411, 'SIG_SF_DHARMA_HERB', 16411, '法纹灵草', 'GATHER',
   '灵岭法纹忽明忽暗，一丛神识灵草随之轻颤，似在回应你的法身。',
   '[{"code":"PICK_HERB","risk":8,"label":"凝神采撷","reward":{"exp":900,"items":[{"code":"SF_SPIRIT_HERB","quantity":2}]}},{"code":"ABSORB_PATTERN","risk":0,"label":"感悟法纹","reward":{"exp":1200}}]',
   'ANY', 20, 1),
  (71500000000016421, 'SIG_SF_VOID_VEIN', 16412, '虚空矿脉', 'RISK',
   '矿脉深处法则碎屑暴涨，一块法纹碎片若隐若现，强取或有反噬。',
   '[{"code":"EXTRACT_SHARD","risk":35,"label":"强取碎片","reward":{"exp":1600,"items":[{"code":"SF_DHARMA_FRAGMENT","quantity":2}],"spiritStone":600}},{"code":"STEADY_MINE","risk":8,"label":"稳妥开采","reward":{"exp":800,"items":[{"code":"SF_DHARMA_FRAGMENT","quantity":1}]}}]',
   'DEEP', 18, 1),
  (71500000000016431, 'SIG_SF_ASCENT_RELIC', 16413, '登仙残墟', 'GATHER',
   '残墟中心悬着一枚温润的登仙核，四周道韵碎片随飞升者残念流转。',
   '[{"code":"COLLECT_CORE","risk":15,"label":"小心收取","reward":{"exp":1500,"items":[{"code":"SF_ASCENT_CORE","quantity":1},{"code":"SF_VOID_SAND","quantity":2}]}},{"code":"COMPREHEND","risk":0,"label":"参悟残念","reward":{"exp":1000}}]',
   'MID', 18, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), event_type=VALUES(event_type), description=VALUES(description), choices_json=VALUES(choices_json), depth_band=VALUES(depth_band), weight=VALUES(weight), enabled=VALUES(enabled);

-- ============ 5) 化神材料（item_template MATERIAL）============
-- 注意：item 段 64000-65999 内 X0001 已被 V125 占位破境丹占用（64001=渡劫丹、65001=飞升丹），材料避开，从 64011 起。
INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (64011, 'SF_SPIRIT_HERB',     '神识灵草', 'MATERIAL', 'RARE',      'SOUL_FORMATION', '吸纳法则余韵而生的灵草，化神炼丹主料。', 1),
  (64012, 'SF_VOID_SAND',       '虚空符砂', 'MATERIAL', 'RARE',      'SOUL_FORMATION', '虚空法则凝成的细砂，化神制符与炼丹辅料。', 1),
  (64013, 'SF_DHARMA_FRAGMENT', '法纹碎片', 'MATERIAL', 'EPIC',      'SOUL_FORMATION', '蕴含完整法纹的矿晶，化神炼器与装备强化主料。', 1),
  (64014, 'SF_ASCENT_CORE',     '登仙核',   'MATERIAL', 'LEGENDARY', 'SOUL_FORMATION', '飞升者遗念凝成的核心，化神破境与顶级炼制关键材料。', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name), item_type=VALUES(item_type), rarity=VALUES(rarity), realm_required=VALUES(realm_required), description=VALUES(description), enabled=VALUES(enabled);

-- ============ 6) 采集闭环（drop_rule GATHER + drop_rule_item，挂 3 探幽节点）============
INSERT INTO drop_rule (id, owner_type, owner_id, owner_code, name, drop_mode, drop_channel, roll_count_min, roll_count_max, priority, enabled) VALUES
  (6600000000016411, 'MAP_NODE', 16411, 'SF_DHARMA_RIDGE_NODE', '法纹灵岭采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016412, 'MAP_NODE', 16412, 'SF_VOID_MINE_NODE',    '虚空矿脉采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1),
  (6600000000016413, 'MAP_NODE', 16413, 'SF_ASCENT_RUINS_NODE', '登仙遗墟采集', 'WEIGHTED', 'GATHER', 1, 1, 10, 1)
ON DUPLICATE KEY UPDATE owner_code=VALUES(owner_code), name=VALUES(name), drop_mode=VALUES(drop_mode), drop_channel=VALUES(drop_channel), enabled=VALUES(enabled);

INSERT INTO drop_rule_item (id, drop_rule_id, target_type, target_id, target_code, probability, weight, quantity_min, quantity_max, enabled) VALUES
  (6700000000016411, 6600000000016411, 'ITEM', 64011, 'SF_SPIRIT_HERB',     NULL, 100, 1, 2, 1),
  (6700000000016412, 6600000000016411, 'ITEM', 64012, 'SF_VOID_SAND',       NULL, 70,  1, 2, 1),
  (6700000000016421, 6600000000016412, 'ITEM', 64013, 'SF_DHARMA_FRAGMENT', NULL, 100, 1, 2, 1),
  (6700000000016431, 6600000000016413, 'ITEM', 64014, 'SF_ASCENT_CORE',     NULL, 60,  1, 1, 1),
  (6700000000016432, 6600000000016413, 'ITEM', 64012, 'SF_VOID_SAND',       NULL, 80,  1, 2, 1)
ON DUPLICATE KEY UPDATE target_code=VALUES(target_code), weight=VALUES(weight), quantity_min=VALUES(quantity_min), quantity_max=VALUES(quantity_max), enabled=VALUES(enabled);

-- ============ 7) 接入路线（化神坛市枢纽 16414 ↔ 既有元婴节点 16309；及洲内路线）============
INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled) VALUES
  (15301, 16309, 16414, 'FLYING', 90, 200, 'SOUL_FORMATION', '{"minRealm":"SOUL_FORMATION"}', 1),
  (15302, 16414, 16309, 'FLYING', 90, 200, 'SOUL_FORMATION', '{"minRealm":"SOUL_FORMATION"}', 1),
  (15303, 16414, 16411, 'FLYING', 30, 60, 'SOUL_FORMATION', '{"default":true}', 1),
  (15304, 16411, 16414, 'FLYING', 30, 60, 'SOUL_FORMATION', '{"default":true}', 1),
  (15305, 16414, 16412, 'FLYING', 35, 70, 'SOUL_FORMATION', '{"default":true}', 1),
  (15306, 16412, 16414, 'FLYING', 35, 70, 'SOUL_FORMATION', '{"default":true}', 1),
  (15307, 16414, 16413, 'FLYING', 40, 80, 'SOUL_FORMATION', '{"default":true}', 1),
  (15308, 16413, 16414, 'FLYING', 40, 80, 'SOUL_FORMATION', '{"default":true}', 1)
ON DUPLICATE KEY UPDATE from_node_id=VALUES(from_node_id), to_node_id=VALUES(to_node_id), route_type=VALUES(route_type), travel_seconds=VALUES(travel_seconds), spirit_stone_cost=VALUES(spirit_stone_cost), min_realm=VALUES(min_realm), enabled=VALUES(enabled);
