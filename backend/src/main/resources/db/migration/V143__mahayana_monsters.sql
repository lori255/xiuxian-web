-- Phase 4 · 大乘纵切 Task6：大乘怪物（g=64-72）+ npc_skill + 节点遭遇（仿合体 V139）。
-- 四维 = canonical(g)×role_coeff。canonical 大乘 r=7：g64 hp680/mp514/atk130/def99 … g72 hp720/mp546/atk138/def107。ID：npc 37001-37007。

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, decision_tree_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds) VALUES
  (37001, 'MA_SAINT_WISP',     '证道游魂', 'MONSTER',  'MAHAYANA', 1, 680, 514, 130,  99, '{"rules":[{"when":"default","action":"MA_METAL_SAINT_EDGE"}]}', '证道圣田的游魂，圣刃凌厉。', '证道之力骤凝，杀机四起。', '游魂溃散为圣光。', '你的圣身在证道中崩解。', 300),
  (37002, 'MA_ABYSS_PROWLER',  '秘渊猎手', 'MONSTER',  'MAHAYANA', 2, 685, 518, 131, 100, '{"rules":[{"when":"default","action":"MA_WATER_SAINT_SURGE"}]}', '潜伏寂灭秘渊的猎手，伺机突袭。', '秘渊一震，圣潮扑面。', '猎手沉回秘渊。', '你被圣潮卷没。', 300),
  (37003, 'MA_DAO_SHADE',      '祖墟圣魂', 'MONSTER',  'MAHAYANA', 3, 690, 522, 132, 101, '{"rules":[{"when":"self_hp_lt_45","action":"MA_ICE_SAINT_LANCE"},{"when":"default","action":"MA_FIRE_SAINT_BLAZE"}]}', '大乘祖墟的执念圣魂，寒焰交织。', '圣魂低吟，证道寒焰并起。', '圣魂化作残念消散。', '你的神识被圣魂蚕食。', 300),
  (37004, 'MA_SAINT_WARDEN',   '证道守卫', 'ELITE',    'MAHAYANA', 4, 904, 684, 173, 133, '{"rules":[{"when":"self_hp_lt_45","action":"MA_THUNDER_SAINT_CAGE"},{"when":"default","action":"MA_METAL_SAINT_EDGE"}]}', '证道凝成的守卫精英，控场凶悍。', '守卫显形，证道雷渊张开。', '守卫的证道溃散。', '你被困于证道雷渊。', 360),
  (37005, 'MA_DAO_DEVOURER',   '噬道圣灵', 'ELITE',    'MAHAYANA', 6, 917, 694, 176, 135, '{"rules":[{"when":"self_hp_lt_45","action":"MA_WOOD_SAINT_BIND"},{"when":"default","action":"MA_FIRE_SAINT_BLAZE"}]}', '秘渊深处的噬道圣灵，封灵噬道。', '圣灵降临，万法噤声。', '圣灵的意念消散。', '你的灵窍被封死。', 360),
  (37006, 'MA_SAINT_GUARDIAN', '证道守关者', 'GUARDIAN','MAHAYANA', 7, 1136, 861, 218, 168, '{"rules":[{"when":"self_hp_lt_45","action":"MA_EARTH_SAINT_WARD"},{"when":"default","action":"MA_THUNDER_SAINT_CAGE"}]}', '镇守大乘祖墟核心的守关者，圣身厚重。', '守关者立于墟心，大乘圣域立起。', '守关者轰然崩解。', '你未能撼动守关者分毫。', 780),
  (37007, 'MA_SAINT_SOVEREIGN','证道主宰', 'GUARDIAN',  'MAHAYANA', 9, 1152, 874, 221, 171, '{"rules":[{"when":"self_hp_lt_45","action":"MA_EARTH_SAINT_WARD"},{"when":"enemy_hp_lt_30","action":"MA_FIRE_SAINT_BLAZE"},{"when":"default","action":"MA_METAL_SAINT_EDGE"}]}', '大乘巅峰的证道主宰，证道加身近乎无解。', '主宰一念，诸法证道。', '主宰的圣身终于黯淡。', '你在主宰面前如蝼蚁。', 1200)
ON DUPLICATE KEY UPDATE name=VALUES(name), npc_type=VALUES(npc_type), realm=VALUES(realm), realm_level=VALUES(realm_level), max_hp=VALUES(max_hp), max_mp=VALUES(max_mp), attack=VALUES(attack), defense=VALUES(defense), decision_tree_json=VALUES(decision_tree_json), respawn_seconds=VALUES(respawn_seconds);

INSERT INTO npc_skill (id, npc_template_id, skill_id, ordinal) VALUES
  (3701001, 37001, 27001, 0),
  (3701002, 37002, 27003, 0),
  (3701003, 37003, 27009, 0), (3701004, 37003, 27002, 1),
  (3701005, 37004, 27001, 0), (3701006, 37004, 27004, 1),
  (3701007, 37005, 27002, 0), (3701008, 37005, 27005, 1),
  (3701009, 37006, 27004, 0), (3701010, 37006, 27006, 1),
  (3701011, 37007, 27001, 0), (3701012, 37007, 27002, 1), (3701013, 37007, 27006, 2)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), ordinal=VALUES(ordinal);

INSERT INTO map_node_npc_encounter (id, map_node_id, npc_template_id, source_type, priority, weight, enabled) VALUES
  (3702001, 16423, 37001, 'WORLD_NODE', 100, 100, 1),
  (3702002, 16423, 37004, 'WORLD_NODE_CORE', 120, 50, 1),
  (3702003, 16424, 37002, 'WORLD_NODE', 100, 100, 1),
  (3702004, 16424, 37005, 'WORLD_NODE_CORE', 120, 50, 1),
  (3702005, 16425, 37003, 'WORLD_NODE', 100, 100, 1),
  (3702006, 16425, 37006, 'WORLD_NODE_CORE', 120, 40, 1),
  (3702007, 16425, 37007, 'WORLD_NODE_CORE', 130, 20, 1)
ON DUPLICATE KEY UPDATE map_node_id=VALUES(map_node_id), npc_template_id=VALUES(npc_template_id), source_type=VALUES(source_type), priority=VALUES(priority), weight=VALUES(weight), enabled=VALUES(enabled);
