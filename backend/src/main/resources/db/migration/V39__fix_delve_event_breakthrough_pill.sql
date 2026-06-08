-- 完整修复：将所有探索事件迁移到探幽系统
-- 问题：V37 迁移脚本的 JOIN 逻辑错误，导致探索事件未能正确迁移到 delve_event_template
-- 解决：使用正确的 region_id -> map_node.id 映射
--   2001->15002, 2002->15003, 2003->15004, 2004->15006(临时洞府/破障丹),
--   2005->15005, 2006->15007, 2007->15008, 2008->15009

INSERT INTO delve_event_template (id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled)
VALUES
    (107001, 'FIELD_HERB_PATCH', 15003, '灵田露草', 'GATHER',
     '田埂边有一片刚凝露的灵草，附近没有明显妖气。',
     JSON_ARRAY(
JSON_OBJECT('code', 'PICK_CAREFULLY', 'label', '谨慎采摘', 'risk', 5, 'reward', JSON_OBJECT('exp', 45, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2)))),
JSON_OBJECT('code', 'ABSORB_AURA', 'label', '就地吐纳', 'risk', 0, 'reward', JSON_OBJECT('exp', 90))
),
     'ANY', 20, 1),
    (107002, 'MIST_MERCHANT', 15004, '雾中行商', 'MERCHANT',
     '一名行商在雾里摆出简陋摊位，只收少量灵石。',
     JSON_ARRAY(
JSON_OBJECT('code', 'BUY_QI_PILL', 'label', '购入凝气丹', 'costSpiritStone', 25, 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1)))),
JSON_OBJECT('code', 'ASK_RUMOR', 'label', '打听遗迹传闻', 'risk', 0, 'reward', JSON_OBJECT('exp', 70, 'spiritStone', 5))
),
     'ANY', 12, 1),
    (107003, 'MIST_BEAST_TRACE', 15004, '妖兽踪迹', 'RISK',
     '潮湿泥地上留下新鲜爪痕，继续追踪可能有收获。',
     JSON_ARRAY(
JSON_OBJECT('code', 'TRACK_BEAST', 'label', '追踪妖兽', 'risk', 35, 'reward', JSON_OBJECT('exp', 130, 'spiritStone', 25, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WOLF_FANG', 'quantity', 1)))),
JSON_OBJECT('code', 'AVOID_BEAST', 'label', '绕路采药', 'risk', 8, 'reward', JSON_OBJECT('exp', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
),
     'DEEP', 15, 1),
    (107004, 'OUTER_SECT_QUIET_POOL', 15002, '山坡静潭', 'REST',
     '山坡背阴处有一汪浅潭，潭面浮着细碎灵光。',
     JSON_ARRAY(
JSON_OBJECT('code', 'MEDITATE_BY_POOL', 'label', '临潭调息', 'risk', 0, 'reward', JSON_OBJECT('exp', 55)),
JSON_OBJECT('code', 'SCOOP_SPIRIT_WATER', 'label', '采集潭水', 'risk', 4, 'reward', JSON_OBJECT('exp', 25, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_HEAL_PILL', 'quantity', 1))))
),
     'EARLY', 12, 1),
    (107005, 'OUTER_SECT_OLD_MARKS', 15002, '旧剑痕', 'CHANCE',
     '山石上残留几道旧剑痕，像是前辈弟子练剑时留下。',
     JSON_ARRAY(
JSON_OBJECT('code', 'STUDY_MARKS', 'label', '观摩剑痕', 'risk', 3, 'reward', JSON_OBJECT('exp', 70)),
JSON_OBJECT('code', 'TRACE_QI_FLOW', 'label', '循气推演', 'risk', 8, 'reward', JSON_OBJECT('exp', 95, 'spiritStone', 6))
),
     'MID', 10, 1),
    (107006, 'FIELD_WATER_ARRAY', 15003, '灵田水阵', 'GATHER',
     '灌溉水阵忽明忽暗，几处阵纹正漏出温和灵气。',
     JSON_ARRAY(
JSON_OBJECT('code', 'REPAIR_ARRAY', 'label', '修补阵纹', 'risk', 12, 'reward', JSON_OBJECT('exp', 75, 'spiritStone', 8)),
JSON_OBJECT('code', 'COLLECT_DEW', 'label', '收集灵露', 'risk', 4, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
),
     'ANY', 12, 1),
    (107007, 'FIELD_BOAR_TRAIL', 15003, '翻土痕迹', 'RISK',
     '灵田边缘被拱出一道深沟，泥土里混着石皮山豕的气味。',
     JSON_ARRAY(
JSON_OBJECT('code', 'SET_SNARE', 'label', '布下简易套索', 'risk', 22, 'reward', JSON_OBJECT('exp', 115, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BONE_TEMPERING_POWDER', 'quantity', 1)))),
JSON_OBJECT('code', 'REPORT_TRACKS', 'label', '记录踪迹上报', 'risk', 5, 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 18))
),
     'DEEP', 10, 1),
    (107008, 'FIELD_SEED_CACHE', 15003, '旧种匣', 'GATHER',
     '废弃草棚下埋着一只木匣，匣中灵种大多已经干瘪。',
     JSON_ARRAY(
JSON_OBJECT('code', 'SORT_SEEDS', 'label', '筛选可用灵种', 'risk', 6, 'reward', JSON_OBJECT('exp', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 2)))),
JSON_OBJECT('code', 'SELL_EMPTY_BOX', 'label', '带回木匣换灵石', 'risk', 2, 'reward', JSON_OBJECT('spiritStone', 22))
),
     'ANY', 8, 1),
    (107009, 'MIST_HERB_RIDGE', 15004, '雾岭药坡', 'GATHER',
     '雾气沿着药坡缓慢滚动，草叶上凝着淡青色露珠。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CLIMB_RIDGE', 'label', '攀上药坡', 'risk', 18, 'reward', JSON_OBJECT('exp', 90, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 3)))),
JSON_OBJECT('code', 'LOW_PATH', 'label', '沿低处采集', 'risk', 9, 'reward', JSON_OBJECT('exp', 55, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
),
     'ANY', 12, 1),
    (107010, 'MIST_ABANDONED_PACK', 15004, '遗落行囊', 'CHANCE',
     '树根旁有只被雾水泡旧的行囊，附近脚印早已散乱。',
     JSON_ARRAY(
JSON_OBJECT('code', 'OPEN_PACK', 'label', '打开行囊', 'risk', 16, 'reward', JSON_OBJECT('spiritStone', 35, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SMALL_SPIRIT_STONE_POUCH', 'quantity', 1)))),
JSON_OBJECT('code', 'SEARCH_AROUND', 'label', '先搜索四周', 'risk', 8, 'reward', JSON_OBJECT('exp', 75))
),
     'MID', 8, 1),
    (107011, 'MIST_POISON_MIASMA', 15004, '瘴雾岔路', 'TRAP',
     '前方雾气泛着淡紫色，草木边缘有被腐蚀过的痕迹。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CROSS_FAST', 'label', '屏息疾行', 'risk', 32, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1)))),
JSON_OBJECT('code', 'DETOUR_SLOWLY', 'label', '绕开瘴雾', 'risk', 10, 'reward', JSON_OBJECT('exp', 65))
),
     'DEEP', 7, 1),
    (107012, 'CAVE_AURA_DRIP', 15006, '洞府灵滴', 'GATHER',
     '临时洞府石乳滴落，灵气在地面汇成细小纹路。',
     JSON_ARRAY(
JSON_OBJECT('code', 'COLLECT_DRIP', 'label', '收集灵滴', 'risk', 8, 'reward', JSON_OBJECT('exp', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1)))),
JSON_OBJECT('code', 'MEDITATE_PATTERN', 'label', '观纹吐纳', 'risk', 4, 'reward', JSON_OBJECT('exp', 150))
),
     'ANY', 12, 1),
    (107013, 'CAVE_LOOSE_SEAL', 15006, '松动禁制', 'TRAP',
     '洞府侧室有一道禁制松动，灵光明灭之间传出轻微震响。',
     JSON_ARRAY(
JSON_OBJECT('code', 'STABILIZE_SEAL', 'label', '稳住禁制', 'risk', 20, 'reward', JSON_OBJECT('exp', 160, 'spiritStone', 30)),
JSON_OBJECT('code', 'DRAW_BACK', 'label', '后撤观察', 'risk', 6, 'reward', JSON_OBJECT('exp', 80))
),
     'DEEP', 8, 1),
    (107014, 'CAVE_WALL_MANTRA', 15006, '壁上残诀', 'CHANCE',
     '洞壁有几行残缺小字，似乎记载着调息关窍。',
     JSON_ARRAY(
JSON_OBJECT('code', 'COPY_MANTRA', 'label', '临摹残诀', 'risk', 12, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BREAKTHROUGH_PILL', 'quantity', 1)))),
JSON_OBJECT('code', 'MEMORIZE_ONLY', 'label', '只记要义', 'risk', 3, 'reward', JSON_OBJECT('exp', 95))
),
     'DEEP', 4, 1),
    (107015, 'RUINS_BROKEN_STELE', 15005, '断碑微光', 'CHANCE',
     '遗迹深处一截断碑微微发亮，碑面残留锋锐刻痕。',
     JSON_ARRAY(
JSON_OBJECT('code', 'TOUCH_STELE', 'label', '触摸碑痕', 'risk', 28, 'reward', JSON_OBJECT('exp', 180, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1)))),
JSON_OBJECT('code', 'RUBBING_STELE', 'label', '拓印碑文', 'risk', 14, 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 35))
),
     'MID', 10, 1),
    (107016, 'RUINS_COLLAPSED_HALL', 15005, '坍塌殿廊', 'TRAP',
     '半截殿廊悬在碎石之间，里面隐约有灵石反光。',
     JSON_ARRAY(
JSON_OBJECT('code', 'ENTER_HALL', 'label', '钻入殿廊', 'risk', 38, 'reward', JSON_OBJECT('spiritStone', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SMALL_SPIRIT_STONE_POUCH', 'quantity', 2)))),
JSON_OBJECT('code', 'PICK_OUTSIDE', 'label', '只取外侧碎石', 'risk', 12, 'reward', JSON_OBJECT('spiritStone', 45, 'exp', 70))
),
     'DEEP', 8, 1),
    (107017, 'RUINS_SWORD_ECHO', 15005, '剑鸣回廊', 'RISK',
     '空荡回廊里传来若有若无的剑鸣，越往深处越刺耳。',
     JSON_ARRAY(
JSON_OBJECT('code', 'FOLLOW_ECHO', 'label', '追随剑鸣', 'risk', 34, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_EDGE_SWORD', 'quantity', 1)))),
JSON_OBJECT('code', 'LISTEN_OUTSIDE', 'label', '廊外听势', 'risk', 10, 'reward', JSON_OBJECT('exp', 95))
),
     'DEEP', 5, 1),
    (107018, 'RUINS_OLD_ALTAR', 15005, '旧祭坛', 'HIDDEN',
     '一座被尘土盖住的祭坛露出边角，阵纹仍有微弱余温。',
     JSON_ARRAY(
JSON_OBJECT('code', 'OFFER_STONES', 'label', '供上灵石', 'costSpiritStone', 40, 'risk', 18, 'reward', JSON_OBJECT('exp', 180, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MIST_JADE_CHARM', 'quantity', 1)))),
JSON_OBJECT('code', 'CLEAN_ALTAR', 'label', '清理阵纹', 'risk', 22, 'reward', JSON_OBJECT('exp', 160, 'spiritStone', 30))
),
     'DEEP', 4, 1),
    (107019, 'CAVE_QUIET_BREATH', 15006, '静息石室', 'REST',
     '石室内没有明显机缘，却有稳定灵气沿地脉缓缓流转。',
     JSON_ARRAY(
JSON_OBJECT('code', 'LONG_BREATH', 'label', '长息吐纳', 'risk', 0, 'reward', JSON_OBJECT('exp', 130)),
JSON_OBJECT('code', 'TRACE_VEIN', 'label', '追索地脉', 'risk', 16, 'reward', JSON_OBJECT('exp', 170, 'spiritStone', 20))
),
     'EARLY', 10, 1),
    (107020, 'FIELD_MARKET_RUNNER', 15003, '坊市跑腿人', 'MERCHANT',
     '一名跑腿弟子路过灵田，正替坊市收购低阶材料。',
     JSON_ARRAY(
JSON_OBJECT('code', 'TRADE_HERBS', 'label', '换取补给', 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1)), 'spiritStone', 8)),
JSON_OBJECT('code', 'ASK_PRICE', 'label', '打听行情', 'risk', 0, 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 18))
),
     'ANY', 7, 1),
    (107021, 'FERRY_SHELL_TIDE', 15007, '退潮灵贝', 'GATHER',
     '清溪退潮后，浅滩石缝里露出一串泛着水光的灵贝。',
     JSON_ARRAY(
JSON_OBJECT('code', 'PRY_SHELLS', 'label', '撬取灵贝', 'risk', 10, 'reward', JSON_OBJECT('exp', 75, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2)))),
JSON_OBJECT('code', 'MARK_TIDE', 'label', '记录潮位', 'risk', 2, 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 16))
),
     'ANY', 12, 1),
    (107022, 'FERRY_PRICE_BOARD', 15007, '渡口价牌', 'MERCHANT',
     '坊市跑船人在木牌上改写收购价，水灵贝和凝露草都被标了红圈。',
     JSON_ARRAY(
JSON_OBJECT('code', 'ASK_BUYER', 'label', '询问买家去向', 'risk', 0, 'reward', JSON_OBJECT('exp', 60, 'spiritStone', 18)),
JSON_OBJECT('code', 'TRADE_SAMPLE', 'label', '换一枚通脉丸', 'costSpiritStone', 36, 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1))))
),
     'ANY', 10, 1),
    (107023, 'FERRY_ESCORT_BOAT', 15007, '护送渡舟', 'RISK',
     '一艘载着药篓的小舟要穿过雾湾，船夫愿付灵石请修士护送。',
     JSON_ARRAY(
JSON_OBJECT('code', 'ESCORT_BOAT', 'label', '护送渡舟', 'risk', 24, 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)))),
JSON_OBJECT('code', 'CHECK_CARGO', 'label', '先验看药篓', 'risk', 8, 'reward', JSON_OBJECT('exp', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
),
     'DEEP', 8, 1),
    (107024, 'FERRY_REED_WHISPER', 15007, '芦苇低语', 'CHANCE',
     '渡口外的芦苇无风自摇，像有水泽精怪在低声模仿人语。',
     JSON_ARRAY(
JSON_OBJECT('code', 'LISTEN_REEDS', 'label', '听辨低语', 'risk', 16, 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1)))),
JSON_OBJECT('code', 'LIGHT_LANTERN', 'label', '点灯驱散水影', 'risk', 6, 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 20))
),
     'MID', 6, 1),
    (107051, 'FERRY_TIDEWARD_STOCK', 15007, '避潮药篓', 'MERCHANT',
     '渡口药篓刚从水路卸下，几瓶避潮丹被单独压在油纸下，船夫正按潮位高低调整价钱。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CHECK_TIDEWARD_STOCK', 'label', '核对避潮药数', 'risk', 0, 'reward', JSON_OBJECT('exp', 82, 'spiritStone', 20)),
JSON_OBJECT('code', 'BUY_TIDEWARD_PILL', 'label', '购入一枚避潮丹', 'costSpiritStone', 46, 'risk', 0, 'reward', JSON_OBJECT('exp', 96, 'items', JSON_ARRAY(JSON_OBJECT('code', 'TIDEWARD_PILL', 'quantity', 1))))
),
     'ANY', 6, 1),
    (107025, 'MINE_SURFACE_ORE', 15008, '露天黑矿', 'GATHER',
     '矿道外侧有几块新裂开的黑铁矿，矿气沉重但尚未深入地底。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CHISEL_ORE', 'label', '凿取矿石', 'risk', 18, 'reward', JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2)))),
JSON_OBJECT('code', 'SORT_LOW_ORE', 'label', '筛出低品矿', 'risk', 6, 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 26))
),
     'ANY', 12, 1),
    (107026, 'MINE_CRACKED_SUPPORT', 15008, '裂木支架', 'TRAP',
     '矿道支架被震裂，若不处理，后续采矿和宗门登记都会更危险。',
     JSON_ARRAY(
JSON_OBJECT('code', 'REINFORCE_SUPPORT', 'label', '加固支架', 'risk', 22, 'reward', JSON_OBJECT('exp', 130, 'spiritStone', 30)),
JSON_OBJECT('code', 'RETREAT_MAP', 'label', '后撤绘制险图', 'risk', 8, 'reward', JSON_OBJECT('exp', 80, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))))
),
     'DEEP', 9, 1),
    (107027, 'MINE_GUARD_FOOTPRINT', 15008, '矿卫足印', 'RISK',
     '矿道湿土上有沉重脚印，边缘还残着土黄色阵光。',
     JSON_ARRAY(
JSON_OBJECT('code', 'FOLLOW_STEPS', 'label', '追踪矿卫', 'risk', 30, 'reward', JSON_OBJECT('exp', 150, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_AXE', 'quantity', 1)))),
JSON_OBJECT('code', 'REPORT_PATTERN', 'label', '记录阵光纹路', 'risk', 10, 'reward', JSON_OBJECT('exp', 90, 'spiritStone', 34))
),
     'DEEP', 7, 1),
    (107028, 'MINE_SECT_MARKER', 15008, '旧宗门界桩', 'HIDDEN',
     '半截界桩埋在矿渣里，上面还能辨认出宗门早年的采矿印记。',
     JSON_ARRAY(
JSON_OBJECT('code', 'RUB_MARKER', 'label', '拓印界桩', 'risk', 12, 'reward', JSON_OBJECT('exp', 115, 'spiritStone', 42)),
JSON_OBJECT('code', 'DIG_MARKER_BASE', 'label', '挖开界桩底座', 'risk', 26, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 3))))
),
     'DEEP', 5, 1),
    (107029, 'WASTE_FIRE_BONE', 15009, '焦土火骨', 'GATHER',
     '焦土里露出数枚温热骨片，火灵已经散去大半。',
     JSON_ARRAY(
JSON_OBJECT('code', 'COLLECT_BONES', 'label', '收取火骨', 'risk', 24, 'reward', JSON_OBJECT('exp', 160, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1)))),
JSON_OBJECT('code', 'COOL_WITH_QI', 'label', '以灵力降温', 'risk', 14, 'reward', JSON_OBJECT('exp', 130, 'spiritStone', 36))
),
     'ANY', 10, 1),
    (107030, 'WASTE_HEAT_MIRAGE', 15009, '热浪幻影', 'TRAP',
     '热浪中浮出一座虚假的石门，稍不留神就会被引向裂谷。',
     JSON_ARRAY(
JSON_OBJECT('code', 'ANCHOR_MIND', 'label', '守心穿过幻影', 'risk', 32, 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1)))),
JSON_OBJECT('code', 'CIRCLE_AROUND', 'label', '绕开热浪', 'risk', 12, 'reward', JSON_OBJECT('exp', 115))
),
     'DEEP', 8, 1),
    (107031, 'WASTE_BEAST_LAIR', 15009, '炎骨兽巢', 'RISK',
     '焦石背后有新鲜爪痕，巢穴边缘堆着被烧裂的兽骨。',
     JSON_ARRAY(
JSON_OBJECT('code', 'BAIT_BEAST', 'label', '诱出炎骨兽', 'risk', 40, 'reward', JSON_OBJECT('exp', 230, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1)))),
JSON_OBJECT('code', 'TAKE_BONE_SAMPLE', 'label', '只取骨片样本', 'risk', 18, 'reward', JSON_OBJECT('exp', 155, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1))))
),
     'DEEP', 5, 1),
    (107032, 'WASTE_PATROL_CAMP', 15009, '废弃巡营', 'CHANCE',
     '旧巡营的旗杆倒在沙里，残旗上还缝着宗门清剿标记。',
     JSON_ARRAY(
JSON_OBJECT('code', 'READ_PATROL_LOG', 'label', '翻看巡营旧录', 'risk', 16, 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 48)),
JSON_OBJECT('code', 'SALVAGE_SUPPLY', 'label', '整理残余补给', 'risk', 20, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1))))
),
     'MID', 7, 1),
    (107033, 'FERRY_WET_DECK', 15007, '湿甲木板', 'TRAP',
     '渡口木板常年湿滑，脚下稍不留神就会滑入水中。',
     JSON_ARRAY(
JSON_OBJECT('code', 'STABILIZE_STEP', 'label', '稳住脚步', 'risk', 8, 'reward', JSON_OBJECT('exp', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
JSON_OBJECT('code', 'USE_WIND', 'label', '借风跃过', 'risk', 14, 'reward', JSON_OBJECT('exp', 85, 'spiritStone', 20))
),
     'DEEP', 10, 1),
    (107034, 'FERRY_CARGO_CHECK', 15007, '渡口货栈', 'MERCHANT',
     '货栈里堆着药篓和矿样，掌柜正在清点能换多少灵石。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CHECK_SACKS', 'label', '清点药篓', 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)), 'spiritStone', 8)),
JSON_OBJECT('code', 'ASK_GUILD', 'label', '询问宗门价目', 'risk', 0, 'reward', JSON_OBJECT('exp', 60, 'spiritStone', 14))
),
     'ANY', 8, 1),
    (107035, 'MINE_GAS_SEEP', 15008, '矿气渗口', 'RISK',
     '黑石矿脉里有一处冒着细碎矿气的裂口，适合采样也适合试手。',
     JSON_ARRAY(
JSON_OBJECT('code', 'SAMPLE_GAS', 'label', '采集矿气样', 'risk', 18, 'reward', JSON_OBJECT('exp', 100, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1)))),
JSON_OBJECT('code', 'CAUTIOUS_LOOK', 'label', '先观察裂口', 'risk', 4, 'reward', JSON_OBJECT('exp', 55, 'spiritStone', 18))
),
     'DEEP', 12, 1),
    (107036, 'MINE_SUPPLY_HEAP', 15008, '矿边补给堆', 'GATHER',
     '采矿营旁边堆着拆开的药包、石砂和坏掉的护腕。',
     JSON_ARRAY(
JSON_OBJECT('code', 'SORT_SUPPLIES', 'label', '整理补给堆', 'risk', 6, 'reward', JSON_OBJECT('exp', 75, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1)))),
JSON_OBJECT('code', 'TAKE_MEDICINE', 'label', '带走药包', 'risk', 2, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'TIDEWARD_PILL', 'quantity', 1))))
),
     'ANY', 10, 1),
    (107037, 'MINE_EARTH_SPIKE', 15008, '石脉突刺', 'TRAP',
     '矿脉边缘的地气突然上涌，地面裂出数道锋利石刺。',
     JSON_ARRAY(
JSON_OBJECT('code', 'DODGE_SPIKES', 'label', '闪避石刺', 'risk', 20, 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 28)),
JSON_OBJECT('code', 'BREAK_SPIKES', 'label', '斩断石刺', 'risk', 28, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))))
),
     'DEEP', 7, 1),
    (107038, 'MINE_OLD_INK_MARK', 15008, '旧墨印记', 'HIDDEN',
     '矿洞旧墙上留着一串磨损严重的宗门墨印，像是早年运送补给时的记号。',
     JSON_ARRAY(
JSON_OBJECT('code', 'TRACE_ROUTE', 'label', '追溯补给路线', 'risk', 10, 'reward', JSON_OBJECT('exp', 95, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
JSON_OBJECT('code', 'COPY_MARK', 'label', '临摹墨印', 'risk', 8, 'reward', JSON_OBJECT('exp', 80, 'spiritStone', 20))
),
     'DEEP', 5, 1),
    (107050, 'MINE_BRACER_CACHE', 15008, '护脉残匣', 'GATHER',
     '矿道侧壁嵌着一只震裂的旧匣，里面压着护腕内衬、铁脉心碎粒和一小包脉纹石砂。',
     JSON_ARRAY(
JSON_OBJECT('code', 'REFIT_BRACER_LINING', 'label', '重整护腕内衬', 'risk', 14, 'reward', JSON_OBJECT('exp', 105, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1)))),
JSON_OBJECT('code', 'PRY_VEIN_CORE', 'label', '撬取铁脉心', 'risk', 24, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))))
),
     'ANY', 6, 1),
    (107039, 'WASTE_EMBER_RIDGE', 15009, '余烬山脊', 'RISK',
     '山脊被炎火反复舔过，石缝里还残留着半干的灰烬和骨片。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CLIMB_RIDGE', 'label', '攀上山脊', 'risk', 22, 'reward', JSON_OBJECT('exp', 140, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1)))),
JSON_OBJECT('code', 'FOLLOW_WIND', 'label', '顺风绕行', 'risk', 8, 'reward', JSON_OBJECT('exp', 80, 'spiritStone', 24))
),
     'DEEP', 11, 1),
    (107040, 'WASTE_BONE_CACHE', 15009, '焦骨藏匣', 'GATHER',
     '半埋在热砂里的旧匣被烧得发黑，匣口仍压着残余禁制。',
     JSON_ARRAY(
JSON_OBJECT('code', 'OPEN_CACHE', 'label', '破开旧匣', 'risk', 30, 'reward', JSON_OBJECT('exp', 175, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1)))),
JSON_OBJECT('code', 'TAKE_ONLY_DUST', 'label', '只取灰骨粉', 'risk', 12, 'reward', JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))))
),
     'ANY', 9, 1),
    (107041, 'WASTE_RESCUE_TORCH', 15009, '焦火求援', 'MERCHANT',
     '一支残破巡营火把还在冒烟，附近似乎有被困的外门弟子。',
     JSON_ARRAY(
JSON_OBJECT('code', 'SAVE_TRAINEE', 'label', '营救外门弟子', 'risk', 18, 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1)))),
JSON_OBJECT('code', 'ASK_ROUTE', 'label', '询问炎荒路线', 'risk', 4, 'reward', JSON_OBJECT('exp', 85, 'spiritStone', 18))
),
     'ANY', 10, 1),
    (107042, 'WASTE_SENTINEL_SHADOW', 15009, '巡卫残影', 'CHANCE',
     '热风里时常浮出一队旧巡卫残影，像是在守着早就烧毁的边界。',
     JSON_ARRAY(
JSON_OBJECT('code', 'FOLLOW_SHADOW', 'label', '顺着残影前进', 'risk', 34, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CHARRED_BONE_ARMGUARD', 'quantity', 1)))),
JSON_OBJECT('code', 'OBSERVE_PATROL', 'label', '记录巡卫步点', 'risk', 10, 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 28))
),
     'MID', 8, 1),
    (107043, 'RUINS_CORE_LIGHT_FILAMENT', 15005, '丹光细缕', 'GATHER',
     '断碑深处有几缕金色丹光沿着裂纹流动，灵压不强，却会牵动初成金丹的气机。',
     JSON_ARRAY(
JSON_OBJECT('code', 'COLLECT_FILAMENT', 'label', '收拢丹光细缕', 'risk', 26, 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1)))),
JSON_OBJECT('code', 'STEADY_BREATH', 'label', '先稳住灵压', 'risk', 12, 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 38))
),
     'ANY', 8, 1),
    (107044, 'RUINS_CORE_PRESSURE_TRACE', 15005, '金影压痕', 'RISK',
     '照影台外围的石阶上压着一圈浅浅金痕，像是丹光照影曾在此试探过来人灵压。',
     JSON_ARRAY(
JSON_OBJECT('code', 'WITHSTAND_TRACE', 'label', '硬接压痕试炼', 'risk', 44, 'reward', JSON_OBJECT('exp', 260, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PRESSURE_PILL', 'quantity', 1)))),
JSON_OBJECT('code', 'READ_PRESSURE_FLOW', 'label', '读出灵压走向', 'risk', 18, 'reward', JSON_OBJECT('exp', 185, 'spiritStone', 54))
),
     'DEEP', 6, 1),
    (107045, 'RUINS_DAIS_SWORD_MARK', 15005, '台边剑痕', 'CHANCE',
     '照影台边缘有一道新近浮出的剑痕，丹光和残碑剑意在裂口处彼此牵引。',
     JSON_ARRAY(
JSON_OBJECT('code', 'TRACE_SWORD_MARK', 'label', '循剑痕引光', 'risk', 32, 'reward', JSON_OBJECT('exp', 220, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1)))),
JSON_OBJECT('code', 'COPY_DAIS_MARK', 'label', '临摹台边纹路', 'risk', 10, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
),
     'MID', 5, 1),
    (107046, 'RUINS_PATTERN_INK_POOL', 15005, '墨纹浅池', 'GATHER',
     '照影台侧面的碎石坑里积着一层淡黑灵液，潮灵墨气息和丹光余纹在水面上缓慢分开。',
     JSON_ARRAY(
JSON_OBJECT('code', 'SKIM_PATTERN_INK', 'label', '撇取墨纹灵液', 'risk', 24, 'reward', JSON_OBJECT('exp', 185, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
JSON_OBJECT('code', 'SETTLE_LIGHT_DUST', 'label', '沉降丹光细尘', 'risk', 30, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
),
     'ANY', 5, 1),
    (107047, 'RUINS_SETTLED_CHARM_RUBBING', 15005, '定佩拓痕', 'CHANCE',
     '一块断碑背面留下了护符压过的浅痕，像是有人曾在这里用丹纹定佩校准过灵压回潮。',
     JSON_ARRAY(
JSON_OBJECT('code', 'RUB_SETTLED_CHARM_TRACE', 'label', '拓下定佩痕路', 'risk', 18, 'reward', JSON_OBJECT('exp', 195, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
JSON_OBJECT('code', 'FOLLOW_RETURNING_PRESSURE', 'label', '顺着回压推演', 'risk', 36, 'reward', JSON_OBJECT('exp', 235, 'spiritStone', 58))
),
     'MID', 4, 1),
    (107048, 'MARKET_PATTERN_INK_QUOTE', 15002, '丹纹墨价', 'MERCHANT',
     '青云坊的墨铺把清溪咸灵墨、照影丹纹残拓和近期回潮行情写在一张窄木牌上，懂行的修士可以用少量灵石换到可用材料。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CHECK_PATTERN_INK_QUOTE', 'label', '核对潮墨行情', 'risk', 0, 'reward', JSON_OBJECT('exp', 95, 'spiritStone', 22)),
JSON_OBJECT('code', 'TRADE_FOR_PATTERN_INK', 'label', '换取一份潮墨', 'costSpiritStone', 32, 'risk', 0, 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
),
     'ANY', 6, 1),
    (107049, 'MARKET_PATTERN_LEDGER_REVIEW', 15002, '墨账复核', 'MERCHANT',
     '青云坊墨铺按新归档的丹纹墨账拆出几张小票，正请过路修士复核潮墨、残拓和符摊用量是否对得上。',
     JSON_ARRAY(
JSON_OBJECT('code', 'RECHECK_LEDGER_LINES', 'label', '复核墨账小票', 'risk', 0, 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 30)),
JSON_OBJECT('code', 'BUY_LEDGER_INK_SAMPLE', 'label', '按账价取一份墨样', 'costSpiritStone', 38, 'risk', 0, 'reward', JSON_OBJECT('exp', 118, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
),
     'ANY', 4, 1),
    (107052, 'FIELD_DEW_POUCH', 15003, '清露药囊', 'GATHER',
     '灵田水阵旁挂着几只收露药囊，里面的清露尚未入炉，适合直接调成低阶补给。',
     JSON_ARRAY(
JSON_OBJECT('code', 'FILTER_WARM_DEW', 'label', '滤出温玉露', 'risk', 6, 'reward', JSON_OBJECT('exp', 55, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1)))),
JSON_OBJECT('code', 'STABILIZE_CLEAR_PILL', 'label', '稳火调清灵丹', 'risk', 18, 'reward', JSON_OBJECT('exp', 85, 'spiritStone', 12, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))))
),
     'ANY', 9, 1),
    (107053, 'MINE_SWORD_BLANK_SLOT', 15008, '剑坯矿槽', 'GATHER',
     '矿道旧槽里还卡着几段粗糙剑坯，黑铁矿气和残碑剑意被压在同一道槽痕中。',
     JSON_ARRAY(
JSON_OBJECT('code', 'SORT_SWORD_BLANKS', 'label', '筛拣剑坯', 'risk', 12, 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2)))),
JSON_OBJECT('code', 'PRY_SHARP_FRAGMENT', 'label', '撬出锋意碎片', 'risk', 26, 'reward', JSON_OBJECT('exp', 145, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
),
     'ANY', 7, 1),
    (107054, 'MINE_SWORD_SIGIL_RETURN_SLOT', 15008, '矿槽回印旧路', 'GATHER',
     '佩印复校后的剑印靠近旧矿槽时微微发热，槽底黑铁矿气与遗迹剑片残注重新浮出，可以复测温锋剑留下的回印痕路。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CHECK_RETURN_SLOT', 'label', '核对回印旧槽', 'risk', 16, 'reward', JSON_OBJECT('exp', 125, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
JSON_OBJECT('code', 'SETTLE_SIGIL_TRACE', 'label', '沉定剑印回痕', 'risk', 30, 'reward', JSON_OBJECT('exp', 165, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
),
     'ANY', 6, 1),
    (107055, 'MINE_JADE_MARROW_SEAM', 15008, '无垢玉髓矿缝', 'GATHER',
     '黑石矿脉深处裂开一线温润白光，玉髓被地气裹住，取出时需要稳住矿压。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CUT_JADE_MARROW', 'label', '剥取玉髓', 'risk', 34, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'PURE_JADE_MARROW', 'quantity', 1)))),
JSON_OBJECT('code', 'MARK_MARROW_SEAM', 'label', '标记矿缝', 'risk', 12, 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 42))
),
     'ANY', 4, 1),
    (107056, 'WASTE_LIGHTNING_SCAR', 15009, '雷痕焦脊', 'RISK',
     '炎荒外缘有一道新裂开的焦脊，残雷在骨灰下游走，偶尔凝出髓光。',
     JSON_ARRAY(
JSON_OBJECT('code', 'DRAW_LIGHTNING_MARROW', 'label', '牵出雷劫髓', 'risk', 46, 'reward', JSON_OBJECT('exp', 280, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LIGHTNING_MARROW', 'quantity', 1)))),
JSON_OBJECT('code', 'GROUND_THUNDER_TRACE', 'label', '导散残雷', 'risk', 24, 'reward', JSON_OBJECT('exp', 180, 'spiritStone', 58))
),
     'DEEP', 3, 1),
    (107057, 'FERRY_ICE_CORE_COLD_POOL', 15007, '寒潭冰核', 'GATHER',
     '清溪支流尽头有一汪寒潭，潭底蓝白灵核随水脉缓慢转动。',
     JSON_ARRAY(
JSON_OBJECT('code', 'DIVE_FOR_ICE_CORE', 'label', '潜取玄冰灵核', 'risk', 42, 'reward', JSON_OBJECT('exp', 250, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MYSTIC_ICE_CORE', 'quantity', 1)))),
JSON_OBJECT('code', 'SAMPLE_COLD_WATER', 'label', '采集寒潭水样', 'risk', 16, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))))
),
     'ANY', 3, 1),
    (107058, 'RUINS_CREATION_DEW_POOL', 15005, '造化灵液浅池', 'HIDDEN',
     '断碑背面的浅池偶尔浮出青金色灵液，像是丹光与草木生机在此交汇。',
     JSON_ARRAY(
JSON_OBJECT('code', 'SKIM_CREATION_DEW', 'label', '撇取造化灵液', 'risk', 38, 'reward', JSON_OBJECT('exp', 260, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CREATION_SPIRIT_DEW', 'quantity', 1)))),
JSON_OBJECT('code', 'SETTLE_DEW_RIPPLE', 'label', '沉降灵液波纹', 'risk', 18, 'reward', JSON_OBJECT('exp', 180, 'spiritStone', 60))
),
     'DEEP', 3, 1),
    (107059, 'RUINS_FIVE_ELEMENT_ORIGIN', 15005, '五行本源裂隙', 'RISK',
     '遗迹深层五色裂隙短暂张开，金木水火土的本源灵机在裂隙边缘凝成小块晶砂。',
     JSON_ARRAY(
JSON_OBJECT('code', 'CONDENSE_ORIGIN', 'label', '凝取五行本源', 'risk', 48, 'reward', JSON_OBJECT('exp', 320, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIVE_ELEMENT_ORIGIN', 'quantity', 1)))),
JSON_OBJECT('code', 'READ_ORIGIN_FLOW', 'label', '辨认本源流向', 'risk', 22, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
),
     'DEEP', 2, 1)
ON DUPLICATE KEY UPDATE
    node_id = VALUES(node_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    depth_band = VALUES(depth_band),
    weight = VALUES(weight),
    enabled = VALUES(enabled);
