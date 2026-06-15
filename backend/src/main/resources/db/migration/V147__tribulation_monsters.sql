-- Phase 5 · 渡劫纵切 Task6：渡劫怪物（g=73-81）+ npc_skill + 节点遭遇（仿大乘 V143）。
-- 四维 = canonical(g)×role_coeff。canonical 渡劫 r=8：g73 hp760/mp576/atk146/def112 … g81 hp800/mp608/atk154/def120。ID：npc 38001-38007。

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, decision_tree_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds) VALUES
  (38001, 'TR_TRIB_WISP',     '劫雷游魂', 'MONSTER',  'TRIBULATION', 1, 760, 576, 146, 112, '{"rules":[{"when":"default","action":"TR_METAL_TRIB_EDGE"}]}', '渡劫雷田的游魂，劫刃凌厉。', '劫雷骤凝，杀机四起。', '游魂溃散为劫光。', '你的劫身在雷劫中崩解。', 320),
  (38002, 'TR_ABYSS_PROWLER', '深渊劫手', 'MONSTER',  'TRIBULATION', 2, 765, 580, 147, 113, '{"rules":[{"when":"default","action":"TR_WATER_TRIB_SURGE"}]}', '潜伏天劫深渊的劫手，伺机突袭。', '深渊一震，劫潮扑面。', '劫手沉回深渊。', '你被劫潮卷没。', 320),
  (38003, 'TR_DAO_SHADE',     '道墟劫魂', 'MONSTER',  'TRIBULATION', 3, 770, 584, 148, 114, '{"rules":[{"when":"self_hp_lt_45","action":"TR_ICE_TRIB_LANCE"},{"when":"default","action":"TR_FIRE_TRIB_BLAZE"}]}', '劫余道墟的执念劫魂，寒焰交织。', '劫魂低吟，劫雷寒焰并起。', '劫魂化作残念消散。', '你的神识被劫魂蚕食。', 320),
  (38004, 'TR_TRIB_WARDEN',   '天劫守卫', 'ELITE',    'TRIBULATION', 4, 1008, 764, 194, 150, '{"rules":[{"when":"self_hp_lt_45","action":"TR_THUNDER_TRIB_CAGE"},{"when":"default","action":"TR_METAL_TRIB_EDGE"}]}', '天劫凝成的守卫精英，控场凶悍。', '守卫显形，天劫雷狱张开。', '守卫的劫力溃散。', '你被困于天劫雷狱。', 380),
  (38005, 'TR_DAO_DEVOURER',  '噬道劫灵', 'ELITE',    'TRIBULATION', 6, 1021, 775, 196, 152, '{"rules":[{"when":"self_hp_lt_45","action":"TR_WOOD_TRIB_BIND"},{"when":"default","action":"TR_FIRE_TRIB_BLAZE"}]}', '深渊深处的噬道劫灵，封灵噬道。', '劫灵降临，万法噤声。', '劫灵的意念消散。', '你的灵窍被封死。', 380),
  (38006, 'TR_TRIB_GUARDIAN', '渡劫守关者', 'GUARDIAN','TRIBULATION', 7, 1264, 960, 243, 189, '{"rules":[{"when":"self_hp_lt_45","action":"TR_EARTH_TRIB_WARD"},{"when":"default","action":"TR_THUNDER_TRIB_CAGE"}]}', '镇守劫余道墟核心的守关者，劫身厚重。', '守关者立于墟心，渡劫劫域立起。', '守关者轰然崩解。', '你未能撼动守关者分毫。', 840),
  (38007, 'TR_TRIB_SOVEREIGN','天劫主宰', 'GUARDIAN',  'TRIBULATION', 9, 1280, 973, 246, 192, '{"rules":[{"when":"self_hp_lt_45","action":"TR_EARTH_TRIB_WARD"},{"when":"enemy_hp_lt_30","action":"TR_FIRE_TRIB_BLAZE"},{"when":"default","action":"TR_METAL_TRIB_EDGE"}]}', '渡劫巅峰的天劫主宰，劫力加身近乎无解。', '主宰一念，天劫加身。', '主宰的劫身终于黯淡。', '你在主宰面前如蝼蚁。', 1320)
ON DUPLICATE KEY UPDATE name=VALUES(name), npc_type=VALUES(npc_type), realm=VALUES(realm), realm_level=VALUES(realm_level), max_hp=VALUES(max_hp), max_mp=VALUES(max_mp), attack=VALUES(attack), defense=VALUES(defense), decision_tree_json=VALUES(decision_tree_json), respawn_seconds=VALUES(respawn_seconds);

INSERT INTO npc_skill (id, npc_template_id, skill_id, ordinal) VALUES
  (3801001, 38001, 28001, 0),
  (3801002, 38002, 28003, 0),
  (3801003, 38003, 28009, 0), (3801004, 38003, 28002, 1),
  (3801005, 38004, 28001, 0), (3801006, 38004, 28004, 1),
  (3801007, 38005, 28002, 0), (3801008, 38005, 28005, 1),
  (3801009, 38006, 28004, 0), (3801010, 38006, 28006, 1),
  (3801011, 38007, 28001, 0), (3801012, 38007, 28002, 1), (3801013, 38007, 28006, 2)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), ordinal=VALUES(ordinal);

INSERT INTO map_node_npc_encounter (id, map_node_id, npc_template_id, source_type, priority, weight, enabled) VALUES
  (3802001, 16427, 38001, 'WORLD_NODE', 100, 100, 1),
  (3802002, 16427, 38004, 'WORLD_NODE_CORE', 120, 50, 1),
  (3802003, 16428, 38002, 'WORLD_NODE', 100, 100, 1),
  (3802004, 16428, 38005, 'WORLD_NODE_CORE', 120, 50, 1),
  (3802005, 16429, 38003, 'WORLD_NODE', 100, 100, 1),
  (3802006, 16429, 38006, 'WORLD_NODE_CORE', 120, 40, 1),
  (3802007, 16429, 38007, 'WORLD_NODE_CORE', 130, 20, 1)
ON DUPLICATE KEY UPDATE map_node_id=VALUES(map_node_id), npc_template_id=VALUES(npc_template_id), source_type=VALUES(source_type), priority=VALUES(priority), weight=VALUES(weight), enabled=VALUES(enabled);
