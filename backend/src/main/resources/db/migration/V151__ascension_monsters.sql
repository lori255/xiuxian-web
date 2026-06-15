-- Phase 6 · 飞升纵切 Task6：飞升怪物（g=82-90，含全境界最高 g=90）+ npc_skill + 节点遭遇（仿渡劫 V147）。
-- 四维 = canonical(g)×role_coeff。canonical 飞升 r=9：g82 hp840/mp638/atk162/def125 … g90 hp880/mp670/atk170/def133（战斗等级顶 90）。ID：npc 39001-39007。

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, decision_tree_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds) VALUES
  (39001, 'AS_IMMORTAL_WISP',  '仙光游魂', 'MONSTER',  'ASCENSION', 1, 840, 638, 162, 125, '{"rules":[{"when":"default","action":"AS_METAL_IMMORTAL_EDGE"}]}', '登仙仙田的游魂，仙刃凌厉。', '仙光骤凝，杀机四起。', '游魂溃散为仙光。', '你的仙身在仙光中崩解。', 340),
  (39002, 'AS_ABYSS_PROWLER',  '深渊仙手', 'MONSTER',  'ASCENSION', 2, 845, 642, 163, 126, '{"rules":[{"when":"default","action":"AS_WATER_IMMORTAL_SURGE"}]}', '潜伏超脱秘渊的仙手，伺机突袭。', '深渊一震，仙潮扑面。', '仙手沉回深渊。', '你被仙潮卷没。', 340),
  (39003, 'AS_DAO_SHADE',      '祖墟仙魂', 'MONSTER',  'ASCENSION', 3, 850, 646, 164, 127, '{"rules":[{"when":"self_hp_lt_45","action":"AS_ICE_IMMORTAL_LANCE"},{"when":"default","action":"AS_FIRE_IMMORTAL_BLAZE"}]}', '飞升祖墟的执念仙魂，寒焰交织。', '仙魂低吟，仙光寒焰并起。', '仙魂化作残念消散。', '你的神识被仙魂蚕食。', 340),
  (39004, 'AS_IMMORTAL_WARDEN','超脱守卫', 'ELITE',    'ASCENSION', 4, 1112, 845, 215, 166, '{"rules":[{"when":"self_hp_lt_45","action":"AS_THUNDER_IMMORTAL_CAGE"},{"when":"default","action":"AS_METAL_IMMORTAL_EDGE"}]}', '超脱凝成的守卫精英，控场凶悍。', '守卫显形，仙雷雷狱张开。', '守卫的仙力溃散。', '你被困于仙雷雷狱。', 400),
  (39005, 'AS_DAO_DEVOURER',   '噬道仙灵', 'ELITE',    'ASCENSION', 6, 1125, 855, 217, 169, '{"rules":[{"when":"self_hp_lt_45","action":"AS_WOOD_IMMORTAL_BIND"},{"when":"default","action":"AS_FIRE_IMMORTAL_BLAZE"}]}', '秘渊深处的噬道仙灵，封灵噬道。', '仙灵降临，万法噤声。', '仙灵的意念消散。', '你的灵窍被封死。', 400),
  (39006, 'AS_IMMORTAL_GUARDIAN','飞升守关者', 'GUARDIAN','ASCENSION', 7, 1392, 1059, 269, 210, '{"rules":[{"when":"self_hp_lt_45","action":"AS_EARTH_IMMORTAL_WARD"},{"when":"default","action":"AS_THUNDER_IMMORTAL_CAGE"}]}', '镇守飞升祖墟核心的守关者，仙身厚重。', '守关者立于墟心，飞升仙域立起。', '守关者轰然崩解。', '你未能撼动守关者分毫。', 900),
  (39007, 'AS_IMMORTAL_SOVEREIGN','飞升主宰', 'GUARDIAN','ASCENSION', 9, 1408, 1072, 272, 213, '{"rules":[{"when":"self_hp_lt_45","action":"AS_EARTH_IMMORTAL_WARD"},{"when":"enemy_hp_lt_30","action":"AS_FIRE_IMMORTAL_BLAZE"},{"when":"default","action":"AS_METAL_IMMORTAL_EDGE"}]}', '飞升巅峰、当世最强的飞升主宰，仙力加身近乎无解。', '主宰一念，诸法飞升。', '主宰的仙身终于黯淡——你已立于此界之巅。', '你在主宰面前如蝼蚁。', 1440)
ON DUPLICATE KEY UPDATE name=VALUES(name), npc_type=VALUES(npc_type), realm=VALUES(realm), realm_level=VALUES(realm_level), max_hp=VALUES(max_hp), max_mp=VALUES(max_mp), attack=VALUES(attack), defense=VALUES(defense), decision_tree_json=VALUES(decision_tree_json), respawn_seconds=VALUES(respawn_seconds);

INSERT INTO npc_skill (id, npc_template_id, skill_id, ordinal) VALUES
  (3901001, 39001, 29001, 0),
  (3901002, 39002, 29003, 0),
  (3901003, 39003, 29009, 0), (3901004, 39003, 29002, 1),
  (3901005, 39004, 29001, 0), (3901006, 39004, 29004, 1),
  (3901007, 39005, 29002, 0), (3901008, 39005, 29005, 1),
  (3901009, 39006, 29004, 0), (3901010, 39006, 29006, 1),
  (3901011, 39007, 29001, 0), (3901012, 39007, 29002, 1), (3901013, 39007, 29006, 2)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), ordinal=VALUES(ordinal);

INSERT INTO map_node_npc_encounter (id, map_node_id, npc_template_id, source_type, priority, weight, enabled) VALUES
  (3902001, 16431, 39001, 'WORLD_NODE', 100, 100, 1),
  (3902002, 16431, 39004, 'WORLD_NODE_CORE', 120, 50, 1),
  (3902003, 16432, 39002, 'WORLD_NODE', 100, 100, 1),
  (3902004, 16432, 39005, 'WORLD_NODE_CORE', 120, 50, 1),
  (3902005, 16433, 39003, 'WORLD_NODE', 100, 100, 1),
  (3902006, 16433, 39006, 'WORLD_NODE_CORE', 120, 40, 1),
  (3902007, 16433, 39007, 'WORLD_NODE_CORE', 130, 20, 1)
ON DUPLICATE KEY UPDATE map_node_id=VALUES(map_node_id), npc_template_id=VALUES(npc_template_id), source_type=VALUES(source_type), priority=VALUES(priority), weight=VALUES(weight), enabled=VALUES(enabled);
