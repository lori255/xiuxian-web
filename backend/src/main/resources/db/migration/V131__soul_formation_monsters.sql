-- 后期内容大扩展 Phase 1 · 化神纵切 Task6：化神怪物（g=37-45）+ npc_skill + 节点遭遇。
-- 四维 = canonical(g)×role_coeff（MONSTER 1.0/ELITE 1.3/GUARDIAN 1.6），MonsterCurveProbe 反向校验落 12% 容差。
-- canonical(化神 r=4): g37 hp440/mp328/atk82/def60 … g45 hp480/mp360/atk90/def68（逐层+5/+4/+1/+1）。
-- ID：npc 34001-34007；npc_skill 3401_xxx；encounter 3402_xxx。

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, decision_tree_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds) VALUES
  (34001, 'SF_DHARMA_WISP',     '法纹游魂', 'MONSTER',  'SOUL_FORMATION', 1, 440, 328,  82,  60, '{"rules":[{"when":"default","action":"SF_METAL_DHARMA_BLADE"}]}', '法纹山岭游荡的残魂，攻势凌厉。', '法纹流转，杀机骤起。', '游魂溃散为点点法光。', '你的法身在法纹中崩解。', 240),
  (34002, 'SF_VOID_LURKER',     '虚空潜伏者', 'MONSTER','SOUL_FORMATION', 2, 445, 332,  83,  61, '{"rules":[{"when":"default","action":"SF_WATER_VOID_TIDE"}]}', '潜伏虚空矿脉的妖物，伺机突袭。', '虚空一冷，潮汐扑面。', '潜伏者沉回虚空。', '你被卷入虚渊。', 240),
  (34003, 'SF_RELIC_SHADE',     '遗墟阴魅', 'MONSTER',  'SOUL_FORMATION', 3, 450, 336,  84,  62, '{"rules":[{"when":"self_hp_lt_45","action":"SF_ICE_SOUL_LANCE"},{"when":"default","action":"SF_FIRE_LAW_PILLAR"}]}', '登仙遗墟的执念阴魅，忽冷忽热。', '阴魅低语，寒火交织。', '阴魅化作残念消散。', '你的神识被阴魅蚕食。', 240),
  (34004, 'SF_LAW_WARDEN',      '法纹守卫', 'ELITE',    'SOUL_FORMATION', 4, 592, 442, 111,  82, '{"rules":[{"when":"self_hp_lt_45","action":"SF_THUNDER_LAW_CAGE"},{"when":"default","action":"SF_METAL_DHARMA_BLADE"}]}', '法纹凝成的守卫精英，控场凶悍。', '守卫显形，雷牢张开。', '守卫的法纹溃散。', '你被困于雷牢。', 300),
  (34005, 'SF_INTENT_REAVER',   '意念收割者', 'ELITE',  'SOUL_FORMATION', 6, 605, 452, 113,  85, '{"rules":[{"when":"self_hp_lt_45","action":"SF_WOOD_LAW_BIND"},{"when":"default","action":"SF_FIRE_LAW_PILLAR"}]}', '神识幽渊的收割者，封灵噬念。', '收割者降临，万木噤声。', '收割者的意念消散。', '你的灵窍被封死。', 300),
  (34006, 'SF_ASCENT_GUARDIAN', '登仙守关者', 'GUARDIAN','SOUL_FORMATION', 7, 752, 563, 141, 106, '{"rules":[{"when":"self_hp_lt_45","action":"SF_EARTH_DHARMA_WARD"},{"when":"default","action":"SF_THUNDER_LAW_CAGE"}]}', '镇守登仙遗墟核心的守关者，法身厚重。', '守关者立于墟心，法天厚壁立起。', '守关者轰然崩解。', '你未能撼动守关者分毫。', 600),
  (34007, 'SF_DHARMA_SOVEREIGN','法天主宰', 'GUARDIAN', 'SOUL_FORMATION', 9, 768, 576, 144, 109, '{"rules":[{"when":"self_hp_lt_45","action":"SF_EARTH_DHARMA_WARD"},{"when":"enemy_hp_lt_30","action":"SF_FIRE_LAW_PILLAR"},{"when":"default","action":"SF_METAL_DHARMA_BLADE"}]}', '化神巅峰的法天主宰，法则加身近乎无解。', '主宰一念，诸法加身。', '主宰的法身终于黯淡。', '你在主宰面前如蝼蚁。', 900)
ON DUPLICATE KEY UPDATE name=VALUES(name), npc_type=VALUES(npc_type), realm=VALUES(realm), realm_level=VALUES(realm_level), max_hp=VALUES(max_hp), max_mp=VALUES(max_mp), attack=VALUES(attack), defense=VALUES(defense), decision_tree_json=VALUES(decision_tree_json), respawn_seconds=VALUES(respawn_seconds);

-- npc_skill：挂化神技能（攻/控/防轮转）
INSERT INTO npc_skill (id, npc_template_id, skill_id, ordinal) VALUES
  (3401001, 34001, 24001, 0),
  (3401002, 34002, 24003, 0),
  (3401003, 34003, 24009, 0), (3401004, 34003, 24002, 1),
  (3401005, 34004, 24001, 0), (3401006, 34004, 24004, 1),
  (3401007, 34005, 24002, 0), (3401008, 34005, 24005, 1),
  (3401009, 34006, 24004, 0), (3401010, 34006, 24006, 1),
  (3401011, 34007, 24001, 0), (3401012, 34007, 24002, 1), (3401013, 34007, 24006, 2)
ON DUPLICATE KEY UPDATE skill_id=VALUES(skill_id), ordinal=VALUES(ordinal);

-- 节点遭遇：把怪挂到化神节点
INSERT INTO map_node_npc_encounter (id, map_node_id, npc_template_id, source_type, priority, weight, enabled) VALUES
  (3402001, 16411, 34001, 'WORLD_NODE', 100, 100, 1),
  (3402002, 16411, 34004, 'WORLD_NODE_CORE', 120, 50, 1),
  (3402003, 16412, 34002, 'WORLD_NODE', 100, 100, 1),
  (3402004, 16412, 34005, 'WORLD_NODE_CORE', 120, 50, 1),
  (3402005, 16413, 34003, 'WORLD_NODE', 100, 100, 1),
  (3402006, 16413, 34006, 'WORLD_NODE_CORE', 120, 40, 1),
  (3402007, 16413, 34007, 'WORLD_NODE_CORE', 130, 20, 1)
ON DUPLICATE KEY UPDATE map_node_id=VALUES(map_node_id), npc_template_id=VALUES(npc_template_id), source_type=VALUES(source_type), priority=VALUES(priority), weight=VALUES(weight), enabled=VALUES(enabled);
