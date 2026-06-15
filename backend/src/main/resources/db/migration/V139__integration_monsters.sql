-- Phase 3 · 合体纵切 Task6：合体怪物（g=55-63）+ npc_skill + 节点遭遇（仿炼虚 V135）。
-- 四维 = canonical(g)×role_coeff。canonical 合体 r=6：g55 hp600/mp452/atk114/def86 … g63 hp640/mp484/atk122/def94。ID：npc 36001-36007。

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, decision_tree_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds) VALUES
  (36001, 'IN_LAW_WISP',     '法则游魂', 'MONSTER',  'INTEGRATION', 1, 600, 452, 114,  86, '{"rules":[{"when":"default","action":"IN_METAL_LAW_EDGE"}]}', '玄合灵田的法则游魂，法刃凌厉。', '法则骤凝，杀机四起。', '游魂溃散为法光。', '你的法身在法则中崩解。', 280),
  (36002, 'IN_ABYSS_PROWLER','深渊猎手', 'MONSTER',  'INTEGRATION', 2, 605, 456, 115,  87, '{"rules":[{"when":"default","action":"IN_WATER_LAW_SURGE"}]}', '潜伏法则深渊的猎手，伺机突袭。', '深渊一震，法潮扑面。', '猎手沉回深渊。', '你被法潮卷没。', 280),
  (36003, 'IN_DAO_SHADE',    '祖墟道魂', 'MONSTER',  'INTEGRATION', 3, 610, 460, 116,  88, '{"rules":[{"when":"self_hp_lt_45","action":"IN_ICE_LAW_LANCE"},{"when":"default","action":"IN_FIRE_LAW_BLAZE"}]}', '合道祖墟的执念道魂，寒焰交织。', '道魂低吟，法则寒焰并起。', '道魂化作残念消散。', '你的神识被道魂蚕食。', 280),
  (36004, 'IN_LAW_WARDEN',   '法则守卫', 'ELITE',    'INTEGRATION', 4, 800, 603, 152, 116, '{"rules":[{"when":"self_hp_lt_45","action":"IN_THUNDER_LAW_CAGE"},{"when":"default","action":"IN_METAL_LAW_EDGE"}]}', '法则凝成的守卫精英，控场凶悍。', '守卫显形，法则雷渊张开。', '守卫的法则溃散。', '你被困于法则雷渊。', 340),
  (36005, 'IN_DAO_DEVOURER', '噬道玄灵', 'ELITE',    'INTEGRATION', 6, 813, 614, 155, 118, '{"rules":[{"when":"self_hp_lt_45","action":"IN_WOOD_LAW_BIND"},{"when":"default","action":"IN_FIRE_LAW_BLAZE"}]}', '深渊深处的噬道玄灵，封灵噬道。', '玄灵降临，万法噤声。', '玄灵的意念消散。', '你的灵窍被封死。', 340),
  (36006, 'IN_LAW_GUARDIAN', '合道守关者', 'GUARDIAN','INTEGRATION', 7, 1008, 762, 192, 147, '{"rules":[{"when":"self_hp_lt_45","action":"IN_EARTH_LAW_WARD"},{"when":"default","action":"IN_THUNDER_LAW_CAGE"}]}', '镇守合道祖墟核心的守关者，法身厚重。', '守关者立于墟心，合体法域立起。', '守关者轰然崩解。', '你未能撼动守关者分毫。', 720),
  (36007, 'IN_LAW_SOVEREIGN','合道主宰', 'GUARDIAN',  'INTEGRATION', 9, 1024, 774, 195, 150, '{"rules":[{"when":"self_hp_lt_45","action":"IN_EARTH_LAW_WARD"},{"when":"enemy_hp_lt_30","action":"IN_FIRE_LAW_BLAZE"},{"when":"default","action":"IN_METAL_LAW_EDGE"}]}', '合体巅峰的合道主宰，法则加身近乎无解。', '主宰一念，诸法合身。', '主宰的法身终于黯淡。', '你在主宰面前如蝼蚁。', 1080)
ON DUPLICATE KEY UPDATE name=VALUES(name), npc_type=VALUES(npc_type), realm=VALUES(realm), realm_level=VALUES(realm_level), max_hp=VALUES(max_hp), max_mp=VALUES(max_mp), attack=VALUES(attack), defense=VALUES(defense), decision_tree_json=VALUES(decision_tree_json), respawn_seconds=VALUES(respawn_seconds);

INSERT INTO npc_skill (id, npc_template_id, skill_id, ordinal) VALUES
  (3601001, 36001, 26001, 0),
  (3601002, 36002, 26003, 0),
  (3601003, 36003, 26009, 0), (3601004, 36003, 26002, 1),
  (3601005, 36004, 26001, 0), (3601006, 36004, 26004, 1),
  (3601007, 36005, 26002, 0), (3601008, 36005, 26005, 1),
  (3601009, 36006, 26004, 0), (3601010, 36006, 26006, 1),
  (3601011, 36007, 26001, 0), (3601012, 36007, 26002, 1), (3601013, 36007, 26006, 2)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), ordinal=VALUES(ordinal);

INSERT INTO map_node_npc_encounter (id, map_node_id, npc_template_id, source_type, priority, weight, enabled) VALUES
  (3602001, 16419, 36001, 'WORLD_NODE', 100, 100, 1),
  (3602002, 16419, 36004, 'WORLD_NODE_CORE', 120, 50, 1),
  (3602003, 16420, 36002, 'WORLD_NODE', 100, 100, 1),
  (3602004, 16420, 36005, 'WORLD_NODE_CORE', 120, 50, 1),
  (3602005, 16421, 36003, 'WORLD_NODE', 100, 100, 1),
  (3602006, 16421, 36006, 'WORLD_NODE_CORE', 120, 40, 1),
  (3602007, 16421, 36007, 'WORLD_NODE_CORE', 130, 20, 1)
ON DUPLICATE KEY UPDATE map_node_id=VALUES(map_node_id), npc_template_id=VALUES(npc_template_id), source_type=VALUES(source_type), priority=VALUES(priority), weight=VALUES(weight), enabled=VALUES(enabled);
