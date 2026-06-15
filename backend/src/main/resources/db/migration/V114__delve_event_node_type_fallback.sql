-- 为每个 node_type 创建一个通用保底事件，关联到所有该类型的探幽节点
-- weight=8（低），depth_band='ANY'，确保所有节点都有至少一个可触发事件
-- 基于实际数据库中的 node_type 值: ABYSS, BEAST_DEN, FERRY, FIELD, FOREST, HERB_FIELD, ICE_FIELD, MARSH, MINE, NECROPOLIS, REEF, RUINS, SKY_CITY, STAR_SEA, THUNDER, VOID_RIFT, VOLCANO, WASTELAND

INSERT INTO delve_event_template
(id, code, node_id, name, event_type, description, choices_json, depth_band, weight, enabled, created_at, updated_at)
SELECT
    71400000000000000 + n.id                        AS id,
    CONCAT('FALLBACK_', mapping.node_type, '_', n.id) AS code,
    n.id                                             AS node_id,
    mapping.event_name                               AS name,
    'GATHER'                                         AS event_type,
    mapping.event_description                        AS description,
    mapping.choices_json                             AS choices_json,
    'ANY'                                            AS depth_band,
    8                                                AS weight,
    1                                                AS enabled,
    CURRENT_TIMESTAMP                                AS created_at,
    CURRENT_TIMESTAMP                                AS updated_at
FROM map_node n
JOIN (
    SELECT 'ABYSS' AS node_type, '深渊回响' AS event_name, '无底的深渊中传来阵阵低吟，黑暗深处似乎有什么东西在蠢蠢欲动。' AS event_description,
           '[{"code":"EXPLORE","risk":0,"label":"小心探索","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"LEAVE","risk":0,"label":"谨慎离开","reward":{"exp":10}}]' AS choices_json
    UNION ALL SELECT 'BEAST_DEN', '兽穴异动', '洞穴深处传来野兽的呼吸声，空气中弥漫着血腥与野性的气息。',
           '[{"code":"COLLECT_BONES","risk":0,"label":"收集兽骨","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"BYPASS","risk":0,"label":"绕路前行","reward":{"exp":10}}]'
    UNION ALL SELECT 'FERRY', '渡口奇遇', '古老的渡口静静矗立，船夫的身影在雾中若隐若现。',
           '[{"code":"TALK","risk":0,"label":"与船夫交谈","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":1}]}},{"code":"DECLINE","risk":0,"label":"不上船","reward":{"exp":10}}]'
    UNION ALL SELECT 'FIELD', '原野灵韵', '广阔的原野上灵气自然流转，天地间一片祥和宁静。',
           '[{"code":"GATHER_HERB","risk":0,"label":"采集灵草","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"PASS","risk":0,"label":"只是路过","reward":{"exp":10}}]'
    UNION ALL SELECT 'FOREST', '林中秘境', '密林深处藏着不为人知的秘密，古树间灵光点点。',
           '[{"code":"SEARCH_MATERIAL","risk":0,"label":"搜寻灵材","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"NO_DEEP","risk":0,"label":"不深入","reward":{"exp":10}}]'
    UNION ALL SELECT 'HERB_FIELD', '药田奇遇', '成片的灵药在此生长，药香四溢，显然是前人精心培育之地。',
           '[{"code":"PICK_HERB","risk":0,"label":"采摘灵药","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":3}]}},{"code":"PRESERVE","risk":0,"label":"保持生态","reward":{"exp":10}}]'
    UNION ALL SELECT 'ICE_FIELD', '冰原异象', '极寒之地冰晶林立，寒气中蕴含着精纯的冰属性灵力。',
           '[{"code":"COLLECT_ICE","risk":0,"label":"收集冰晶","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"BYPASS_ICE","risk":0,"label":"绕过","reward":{"exp":10}}]'
    UNION ALL SELECT 'MARSH', '沼泽迷雾', '浓雾笼罩的沼泽地危机四伏，但也孕育着珍稀的水属性灵材。',
           '[{"code":"FIND_WATER_MATERIAL","risk":0,"label":"寻找水灵材","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"AVOID_MARSH","risk":0,"label":"避开沼泽","reward":{"exp":10}}]'
    UNION ALL SELECT 'MINE', '矿洞深处', '废弃的矿洞中仍有灵矿的微光闪烁，墙壁上的矿脉若隐若现。',
           '[{"code":"MINE_ORE","risk":0,"label":"采集矿石","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":3}]}},{"code":"LATER","risk":0,"label":"留待他日","reward":{"exp":10}}]'
    UNION ALL SELECT 'NECROPOLIS', '亡者之城', '古老的陵墓群静默无声，死寂中透着诡异的灵力波动。',
           '[{"code":"SEARCH_RELIC","risk":0,"label":"搜寻遗物","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"NO_DISTURB","risk":0,"label":"不打扰亡者","reward":{"exp":10}}]'
    UNION ALL SELECT 'REEF', '暗礁奇景', '海中暗礁林立，礁石间藏有海洋灵兽留下的宝物。',
           '[{"code":"DIVE_EXPLORE","risk":0,"label":"潜入探索","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"WATCH","risk":0,"label":"远观","reward":{"exp":10}}]'
    UNION ALL SELECT 'RUINS', '遗迹探秘', '倾颓的建筑诉说着往昔的辉煌，断壁残垣间仍有法阵运转的痕迹。',
           '[{"code":"SEARCH_RUINS","risk":0,"label":"搜索遗迹","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"BYPASS_RUINS","risk":0,"label":"绕过遗迹","reward":{"exp":10}}]'
    UNION ALL SELECT 'SKY_CITY', '天空之城', '浮空的建筑群在云端若隐若现，散发着古老而强大的气息。',
           '[{"code":"EXPLORE_BUILDING","risk":0,"label":"探索建筑","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"WATCH_FAR","risk":0,"label":"远观而不登","reward":{"exp":10}}]'
    UNION ALL SELECT 'STAR_SEA', '星海漫游', '虚空中繁星点点，每一颗都蕴含着精纯的星辰之力。',
           '[{"code":"ABSORB_STAR","risk":0,"label":"吸收星力","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":3}]}},{"code":"JUST_WATCH","risk":0,"label":"只是观赏","reward":{"exp":10}}]'
    UNION ALL SELECT 'THUNDER', '雷域惊变', '雷霆在此汇聚，电光闪烁间天地威能尽显。',
           '[{"code":"CULTIVATE_THUNDER","risk":0,"label":"借雷修炼","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"AVOID_THUNDER","risk":0,"label":"避开雷域","reward":{"exp":10}}]'
    UNION ALL SELECT 'VOID_RIFT', '虚空裂隙', '空间的裂缝在此显现，裂隙中透出异世界的气息。',
           '[{"code":"PROBE_RIFT","risk":0,"label":"探查裂隙","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"STAY_AWAY","risk":0,"label":"远离裂隙","reward":{"exp":10}}]'
    UNION ALL SELECT 'VOLCANO', '火山深处', '岩浆涌动，炽热的火焰灵力在地底奔腾。',
           '[{"code":"COLLECT_FIRE_CRYSTAL","risk":0,"label":"采集火灵晶","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"RETREAT","risk":0,"label":"撤离","reward":{"exp":10}}]'
    UNION ALL SELECT 'WASTELAND', '荒地遗迹', '荒芜的大地上散落着古代文明的遗物，风沙中透着沧桑。',
           '[{"code":"SEARCH_RELIC_WASTELAND","risk":0,"label":"搜寻遗物","reward":{"exp":30,"items":[{"code":"SPIRIT_HERB","quantity":2}]}},{"code":"MOVE_ON","risk":0,"label":"继续前行","reward":{"exp":10}}]'
) AS mapping ON n.node_type = mapping.node_type
WHERE n.archetype_code IS NOT NULL
  AND n.enabled = 1
  AND NOT EXISTS (
      SELECT 1 FROM delve_event_template e
      WHERE e.node_id = n.id AND e.code LIKE CONCAT('FALLBACK_', mapping.node_type, '_', n.id)
  );
