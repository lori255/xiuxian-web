-- Phase 2 · 炼虚纵切 Task6：炼虚怪物（g=46-54）+ npc_skill + 节点遭遇（仿化神 V131）。
-- 四维 = canonical(g)×role_coeff（MONSTER 1.0/ELITE 1.3/GUARDIAN 1.6）。canonical 炼虚 r=5：g46 hp520/mp390/atk98/def73 … g54 hp560/mp422/atk106/def81。
-- ID：npc 35001-35007。

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, decision_tree_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds) VALUES
  (35001, 'VR_STAR_WISP',      '星墟游灵', 'MONSTER',  'VOID_REFINEMENT', 1, 520, 390,  98,  73, '{"rules":[{"when":"default","action":"VR_METAL_VOID_EDGE"}]}', '周天星墟的游灵，星力为刃。', '星力骤凝，杀机四起。', '游灵散为点点星芒。', '你的法身在星力中崩解。', 260),
  (35002, 'VR_RIFT_PROWLER',   '裂界猎手', 'MONSTER',  'VOID_REFINEMENT', 2, 525, 394,  99,  74, '{"rules":[{"when":"default","action":"VR_WATER_VOID_SURGE"}]}', '潜伏虚空裂界的猎手，伺机突袭。', '裂界一震，潮涌而来。', '猎手沉回裂界。', '你被卷入虚空乱流。', 260),
  (35003, 'VR_DAO_SHADE',      '道墟残灵', 'MONSTER',  'VOID_REFINEMENT', 3, 530, 398, 100,  75, '{"rules":[{"when":"self_hp_lt_45","action":"VR_ICE_VOID_LANCE"},{"when":"default","action":"VR_FIRE_STAR_BLAZE"}]}', '返虚道墟的执念残灵，寒焰交织。', '残灵低吟，星焰寒锥并起。', '残灵化作残念消散。', '你的神识被残灵蚕食。', 260),
  (35004, 'VR_VOID_WARDEN',    '太虚守卫', 'ELITE',    'VOID_REFINEMENT', 4, 696, 523, 131,  99, '{"rules":[{"when":"self_hp_lt_45","action":"VR_THUNDER_VOID_CAGE"},{"when":"default","action":"VR_METAL_VOID_EDGE"}]}', '太虚法则凝成的守卫精英，控场凶悍。', '守卫显形，雷狱张开。', '守卫的太虚法纹溃散。', '你被困于太虚雷狱。', 320),
  (35005, 'VR_INTENT_DEVOURER','噬念虚灵', 'ELITE',    'VOID_REFINEMENT', 6, 709, 533, 134, 101, '{"rules":[{"when":"self_hp_lt_45","action":"VR_WOOD_VOID_BIND"},{"when":"default","action":"VR_FIRE_STAR_BLAZE"}]}', '裂界深处的噬念虚灵，封灵噬念。', '虚灵降临，万法噤声。', '虚灵的意念消散。', '你的灵窍被封死。', 320),
  (35006, 'VR_VOID_GUARDIAN',  '返虚守关者', 'GUARDIAN','VOID_REFINEMENT', 7, 880, 662, 166, 126, '{"rules":[{"when":"self_hp_lt_45","action":"VR_EARTH_VOID_WARD"},{"when":"default","action":"VR_THUNDER_VOID_CAGE"}]}', '镇守返虚道墟核心的守关者，法身厚重。', '守关者立于墟心，太虚法域立起。', '守关者轰然崩解。', '你未能撼动守关者分毫。', 660),
  (35007, 'VR_VOID_SOVEREIGN', '太虚主宰', 'GUARDIAN',  'VOID_REFINEMENT', 9, 896, 675, 170, 130, '{"rules":[{"when":"self_hp_lt_45","action":"VR_EARTH_VOID_WARD"},{"when":"enemy_hp_lt_30","action":"VR_FIRE_STAR_BLAZE"},{"when":"default","action":"VR_METAL_VOID_EDGE"}]}', '炼虚巅峰的太虚主宰，法则加身近乎无解。', '主宰一念，太虚加身。', '主宰的法身终于黯淡。', '你在主宰面前如蝼蚁。', 960)
ON DUPLICATE KEY UPDATE name=VALUES(name), npc_type=VALUES(npc_type), realm=VALUES(realm), realm_level=VALUES(realm_level), max_hp=VALUES(max_hp), max_mp=VALUES(max_mp), attack=VALUES(attack), defense=VALUES(defense), decision_tree_json=VALUES(decision_tree_json), respawn_seconds=VALUES(respawn_seconds);

INSERT INTO npc_skill (id, npc_template_id, skill_id, ordinal) VALUES
  (3501001, 35001, 25001, 0),
  (3501002, 35002, 25003, 0),
  (3501003, 35003, 25009, 0), (3501004, 35003, 25002, 1),
  (3501005, 35004, 25001, 0), (3501006, 35004, 25004, 1),
  (3501007, 35005, 25002, 0), (3501008, 35005, 25005, 1),
  (3501009, 35006, 25004, 0), (3501010, 35006, 25006, 1),
  (3501011, 35007, 25001, 0), (3501012, 35007, 25002, 1), (3501013, 35007, 25006, 2)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), ordinal=VALUES(ordinal);

INSERT INTO map_node_npc_encounter (id, map_node_id, npc_template_id, source_type, priority, weight, enabled) VALUES
  (3502001, 16415, 35001, 'WORLD_NODE', 100, 100, 1),
  (3502002, 16415, 35004, 'WORLD_NODE_CORE', 120, 50, 1),
  (3502003, 16416, 35002, 'WORLD_NODE', 100, 100, 1),
  (3502004, 16416, 35005, 'WORLD_NODE_CORE', 120, 50, 1),
  (3502005, 16417, 35003, 'WORLD_NODE', 100, 100, 1),
  (3502006, 16417, 35006, 'WORLD_NODE_CORE', 120, 40, 1),
  (3502007, 16417, 35007, 'WORLD_NODE_CORE', 130, 20, 1)
ON DUPLICATE KEY UPDATE map_node_id=VALUES(map_node_id), npc_template_id=VALUES(npc_template_id), source_type=VALUES(source_type), priority=VALUES(priority), weight=VALUES(weight), enabled=VALUES(enabled);
