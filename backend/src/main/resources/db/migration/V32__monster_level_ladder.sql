-- V32 怪物等级阶梯 + 等级压制：
--   1) 等级压制开关与强度（配合 BattleEngine.LevelSuppression / BattleService.levelSuppression 代码）。
--      综合战斗等级 = 境界序号*9 + 层数；高打低增伤、低打高减伤，差距越大越夸张，使跨等级作战困难。
--   2) 补齐金丹/元婴境界的怪物，并按区域(min_realm)分布到对应高阶地图，让“不同等级的怪物分布在不同地图”。
--   新怪物掉落表带对应境界的装备/材料/丹药（装备也计入普通战斗掉落）。
-- 全部为新增数据/配置，不改动既有怪物与刷新点。

-- 1) 等级压制配置（per_level_percent / max_percent 任一为 0 即关闭压制）
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('battle.level_suppression.per_level_percent', '6', '每点战斗等级差带来的伤害增减百分比（高打低增伤/低打高减伤）', 1),
    ('battle.level_suppression.max_percent', '85', '等级压制对最终伤害的最大增减百分比上限', 1)
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);

-- 2) 新增金丹 / 元婴怪物模板（ID 3016 起，避开既有 3001-3015）
INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds)
VALUES
    (3016, 'THUNDER_ROC', '雷羽鹏', 'ELITE', 'GOLDEN_CORE', 2, 540, 200, 60, 34,
        JSON_ARRAY('THUNDER_STRIKE', 'GOLDEN_CORE_PRESSURE', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_40', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'default', 'action', 'THUNDER_STRIKE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 150, 'max', 240), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.28), JSON_OBJECT('item', 'CORE_TREAD_BOOTS', 'chance', 0.06), JSON_OBJECT('item', 'CORE_REVIVE_PILL', 'chance', 0.08)),
        '盘踞雷鸣高原的金丹妖禽，振翅时能牵引云中雷火。', '雷羽鹏长鸣一声，羽间的雷光骤然炸开。', '雷羽鹏折翼坠地，残雷散入高原乱石。', '雷光裹住你的身形，护体灵光被劈得四散。', 2400),
    (3017, 'FROST_PALACE_GUARD', '寒宫玄卫', 'GUARDIAN', 'GOLDEN_CORE', 3, 600, 210, 58, 44,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'EARTH_GUARD', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'GOLDEN_CORE_PRESSURE'), JSON_OBJECT('when', 'default', 'action', 'EARTH_GUARD'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 160, 'max', 250), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.30), JSON_OBJECT('item', 'CORE_GUARD_ARMOR', 'chance', 0.05), JSON_OBJECT('item', 'JADE_DETOX_PILL', 'chance', 0.08)),
        '镇守北溟寒宫外墙的玄卫傀，体表覆着经年不化的玄冰。', '寒宫玄卫举起冰戟，殿前寒气陡然凝实。', '玄卫的冰甲层层剥落，最终化作一滩寒水。', '冰戟封住你的经脉，刺骨寒意直透丹田。', 2700),
    (3018, 'STAR_SAND_SERPENT', '星砂巨蟒', 'MONSTER', 'GOLDEN_CORE', 4, 580, 180, 66, 36,
        JSON_ARRAY('CRACK_STONE_STRIKE', 'GOLDEN_CORE_PRESSURE'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'enemy_has_shield', 'action', 'GOLDEN_CORE_PRESSURE'), JSON_OBJECT('when', 'default', 'action', 'CRACK_STONE_STRIKE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 170, 'max', 260), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.30), JSON_OBJECT('item', 'CORE_FLOW_ROBE', 'chance', 0.05), JSON_OBJECT('item', 'CORE_REVIVE_PILL', 'chance', 0.08)),
        '潜行于星砂外环的巨蟒，鳞上沾满会反光的星砂。', '星砂巨蟒昂首吐信，砂砾随它的嘶鸣翻涌。', '巨蟒七寸被破，盘绕的身躯瘫软进星砂里。', '蟒身一卷，你被掀翻在漫天星砂之中。', 2100),
    (3019, 'FALLEN_STAR_REVENANT', '坠星残魂', 'ELITE', 'GOLDEN_CORE', 6, 680, 220, 74, 42,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'EMBER_BLADE', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'default', 'action', 'EMBER_BLADE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 200, 'max', 300), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.34), JSON_OBJECT('item', 'CORE_LIGHT_SWORD', 'chance', 0.05), JSON_OBJECT('item', 'CORE_BREAKTHROUGH_PILL', 'chance', 0.07)),
        '坠星古航路上未散的修士残魂，仍执着地演练当年的剑招。', '坠星残魂凝出半透明的剑影，航路碎石随之浮起。', '残魂的剑影骤然崩散，归于古航路的尘埃。', '残魂剑影贯穿你的护体灵光，寒意顺剑势蔓延。', 3000),
    (3020, 'GHOST_FERRY_REAVER', '鬼渡夺魄修', 'ELITE', 'GOLDEN_CORE', 7, 720, 220, 78, 44,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'WIND_CUT', 'WOOD_HEALING'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_40', 'action', 'WOOD_HEALING'), JSON_OBJECT('when', 'default', 'action', 'WIND_CUT'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 210, 'max', 320), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.34), JSON_OBJECT('item', 'CORE_TREAD_BOOTS', 'chance', 0.06), JSON_OBJECT('item', 'CORE_REVIVE_PILL', 'chance', 0.08)),
        '游荡在鬼雾渡口的邪修，专夺往来修士的魂魄炼术。', '夺魄修自雾中浮现，指间缠着幽幽魂火。', '夺魄修的魂火被反噬，惨叫着溃散进鬼雾。', '魂火扑面，你的神识一阵刺痛几欲失守。', 2700),
    (3021, 'CLOUD_FORGE_SENTINEL', '云炉守阵傀', 'GUARDIAN', 'GOLDEN_CORE', 9, 820, 240, 84, 58,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'EARTH_GUARD', 'EMBER_BLADE'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_50', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'GOLDEN_CORE_PRESSURE'), JSON_OBJECT('when', 'default', 'action', 'EMBER_BLADE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 240, 'max', 360), JSON_OBJECT('item', 'CORE_LIGHT_FRAGMENT', 'chance', 0.40), JSON_OBJECT('item', 'CORE_GUARD_ARMOR', 'chance', 0.07), JSON_OBJECT('item', 'STARSOUL_INSIGHT_PILL', 'chance', 0.05)),
        '守护云炉天市核心炉阵的重型傀儡，炉火常年在它体内灼烧。', '守阵傀炉口大张，灼热的炉火顺臂甲奔涌。', '守阵傀的炉火彻底熄灭，沉重躯壳轰然崩解。', '炉火裹住你的身形，连呼吸都带着灼痛。', 3000),
    (3022, 'STARGATE_VOID_SHADE', '星门虚影', 'ELITE', 'NASCHANT_SOUL', 1, 760, 260, 80, 50,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'THUNDER_STRIKE', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'default', 'action', 'THUNDER_STRIKE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 260, 'max', 380), JSON_OBJECT('item', 'VOID_SOUL_CRYSTAL', 'chance', 0.30), JSON_OBJECT('item', 'NASCENT_THUNDER_SPEAR', 'chance', 0.05), JSON_OBJECT('item', 'NASCENT_REVIVE_PILL', 'chance', 0.07)),
        '天幕星门开阖间渗出的虚影，带着元婴出窍般的缥缈灵压。', '星门虚影自门缝中渗出，虚空随之轻轻震颤。', '虚影被打散回星门，门缝缓缓阖上。', '虚影一抹而过，你的神魂险些被卷入星门。', 3000),
    (3023, 'NETHER_BONE_GENERAL', '冥河骨将', 'GUARDIAN', 'NASCHANT_SOUL', 3, 880, 260, 86, 62,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'EARTH_GUARD', 'EMBER_BLADE'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_50', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'default', 'action', 'EMBER_BLADE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 280, 'max', 400), JSON_OBJECT('item', 'VOID_SOUL_CRYSTAL', 'chance', 0.32), JSON_OBJECT('item', 'NASCENT_STAR_ARMOR', 'chance', 0.04), JSON_OBJECT('item', 'NASCENT_SPIRIT_PILL', 'chance', 0.07)),
        '统御冥河骨原的骨将，身披由万千枯骨拼成的重甲。', '冥河骨将顿地一戟，骨原上的枯骨纷纷直立。', '骨将的甲胄四分五裂，重新散回冥河骨原。', '骨戟扫过，你被掀翻在冰冷的骨堆之间。', 3300),
    (3024, 'YELLOW_SPRING_WRAITH', '黄泉怨灵', 'MONSTER', 'NASCHANT_SOUL', 5, 920, 280, 94, 58,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'WIND_CUT', 'WOOD_HEALING'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_40', 'action', 'WOOD_HEALING'), JSON_OBJECT('when', 'default', 'action', 'WIND_CUT'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 300, 'max', 420), JSON_OBJECT('item', 'VOID_SOUL_CRYSTAL', 'chance', 0.34), JSON_OBJECT('item', 'NASCENT_STARTREAD_BOOTS', 'chance', 0.04), JSON_OBJECT('item', 'STARSOUL_INSIGHT_PILL', 'chance', 0.06)),
        '游荡黄泉旧都的怨灵，因执念不散而化作元婴级的厉魂。', '黄泉怨灵发出凄厉长啸，旧都的残垣随之呜咽。', '怨灵的执念被化开，长啸渐渐归于沉寂。', '怨灵之啸钻入识海，你的神识被搅得一片混乱。', 3000),
    (3025, 'VOID_TIDE_LEVIATHAN', '虚潮巨兽', 'ELITE', 'NASCHANT_SOUL', 7, 1040, 280, 100, 66,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'EMBER_BLADE', 'WATER_SHIELD'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'default', 'action', 'EMBER_BLADE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 340, 'max', 480), JSON_OBJECT('item', 'VOID_SOUL_CRYSTAL', 'chance', 0.36), JSON_OBJECT('item', 'NASCENT_SOUL_CHARM', 'chance', 0.04), JSON_OBJECT('item', 'NASCENT_REVIVE_PILL', 'chance', 0.08)),
        '潜伏天幕星门外虚空潮汐中的巨兽，吞吐间能掀起虚潮。', '虚潮巨兽自虚空浮现，周遭灵潮被它搅成漩涡。', '巨兽被逼回虚空，翻涌的虚潮缓缓平息。', '虚潮拍下，你连同护体灵光一起被卷入漩涡。', 3600),
    (3026, 'NETHER_KING_REMNANT', '冥君残识', 'GUARDIAN', 'NASCHANT_SOUL', 9, 1280, 320, 114, 80,
        JSON_ARRAY('GOLDEN_CORE_PRESSURE', 'THUNDER_STRIKE', 'EMBER_BLADE', 'WOOD_HEALING'),
        JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_35', 'action', 'WOOD_HEALING'), JSON_OBJECT('when', 'self_hp_lt_60', 'action', 'EMBER_BLADE'), JSON_OBJECT('when', 'default', 'action', 'THUNDER_STRIKE'))),
        JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 420, 'max', 600), JSON_OBJECT('item', 'VOID_SOUL_CRYSTAL', 'chance', 0.45), JSON_OBJECT('item', 'NASCENT_VOID_BLADE', 'chance', 0.05), JSON_OBJECT('item', 'NASCENT_TRIBULATION_PILL', 'chance', 0.06)),
        '黄泉旧都深处残留的冥君神识，是这片绝境最凶险的存在。', '冥君残识睁开虚眼，整座旧都的怨气向它汇聚。', '冥君残识终于溃散，旧都的怨气随之沉降。', '冥君神识俯压而下，你的神魂在它的威压下几近崩溃。', 5400)
ON DUPLICATE KEY UPDATE
    name = VALUES(name), npc_type = VALUES(npc_type), realm = VALUES(realm), realm_level = VALUES(realm_level),
    max_hp = VALUES(max_hp), max_mp = VALUES(max_mp), attack = VALUES(attack), defense = VALUES(defense),
    skills_json = VALUES(skills_json), decision_tree_json = VALUES(decision_tree_json), drop_table_json = VALUES(drop_table_json),
    profile_text = VALUES(profile_text), opening_line = VALUES(opening_line), defeat_line = VALUES(defeat_line),
    victory_line = VALUES(victory_line), respawn_seconds = VALUES(respawn_seconds);

-- 3) 刷新点：把新怪物分布到对应境界的区域（ID 4017 起，避开既有 4001-4016）
INSERT INTO npc_spawn (id, template_id, region_id, max_count, respawn_seconds)
VALUES
    (4017, 3016, 2302, 2, 2400),  -- 雷羽鹏 -> 雷鸣高原(金丹)
    (4018, 3017, 2203, 1, 2700),  -- 寒宫玄卫 -> 北溟寒宫(金丹)
    (4019, 3018, 2401, 2, 2100),  -- 星砂巨蟒 -> 星砂外环(金丹)
    (4020, 3019, 2402, 1, 3000),  -- 坠星残魂 -> 坠星古航路(金丹)
    (4021, 3020, 2501, 1, 2700),  -- 鬼渡夺魄修 -> 鬼雾渡口(金丹)
    (4022, 3021, 2303, 1, 3000),  -- 云炉守阵傀 -> 云炉天市(金丹)
    (4023, 3022, 2403, 1, 3000),  -- 星门虚影 -> 天幕星门(元婴)
    (4024, 3023, 2502, 1, 3300),  -- 冥河骨将 -> 冥河骨原(元婴)
    (4025, 3024, 2503, 2, 3000),  -- 黄泉怨灵 -> 黄泉旧都(元婴)
    (4026, 3025, 2403, 1, 3600),  -- 虚潮巨兽 -> 天幕星门(元婴)
    (4027, 3026, 2503, 1, 5400)   -- 冥君残识 -> 黄泉旧都(元婴)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id), region_id = VALUES(region_id),
    max_count = VALUES(max_count), respawn_seconds = VALUES(respawn_seconds);
