-- 为重点图节点补充专属事件（signature）以丰富玩法体验
-- 权重20，优先于保底事件（weight 8）出现

INSERT INTO delve_event_template
(id, code, name, node_id, event_type, choices_json, depth_band, weight, description, enabled, created_at)
VALUES
-- 金丹照影台（15010）三深度专属事件
(71400000001501001, 'SIG_15010_EARLY', '结丹异香', 15010, 'GATHER',
 '[{"code":"COLLECT_PILLS","risk":0,"label":"收集废丹","reward":{"exp":40,"items":[{"code":"SPIRIT_HERB","quantity":3}]}},{"code":"IGNORE_PILLS","risk":0,"label":"继续前进","reward":{"exp":15}}]',
 'EARLY', 20, '空气中飘着淡淡的药香，地上散落着几枚废丹，你捡起来细细品鉴。', 1, UTC_TIMESTAMP()),
(71400000001501002, 'SIG_15010_MID', '照影悟道', 15010, 'GATHER',
 '[{"code":"MEDITATE_MIRROR","risk":0,"label":"凝神观照","reward":{"exp":50,"items":[{"code":"SPIRIT_HERB","quantity":4}]}},{"code":"LEAVE_MIRROR","risk":0,"label":"离开此地","reward":{"exp":20}}]',
 'MID', 20, '照影台前水波荡漾，你凝神观照，恍惚间窥见自己结丹那日的光景。', 1, UTC_TIMESTAMP()),
(71400000001501003, 'SIG_15010_DEEP', '丹劫余波', 15010, 'GATHER',
 '[{"code":"COLLECT_ASH","risk":0,"label":"收集劫灰","reward":{"exp":60,"items":[{"code":"SPIRIT_HERB","quantity":5}]}},{"code":"AVOID_ASH","risk":0,"label":"绕过此处","reward":{"exp":25}}]',
 'DEEP', 20, '台座深处还残留着雷劫灼痕，你小心翼翼地收集了一些劫灰，或许能用来炼器。', 1, UTC_TIMESTAMP()),

-- 潮王旧祠（16010）专属事件
(71400000001601001, 'SIG_16010_MID', '潮王祭品', 16010, 'GATHER',
 '[{"code":"TAKE_ARTIFACTS","risk":0,"label":"取走法器","reward":{"exp":50,"items":[{"code":"SPIRIT_HERB","quantity":4}]}},{"code":"LEAVE_SHRINE","risk":0,"label":"不动祭品","reward":{"exp":20}}]',
 'MID', 20, '祠堂供桌上摆着几件陈旧的法器，虽然灵气已散，但材质上佳，你取走了。', 1, UTC_TIMESTAMP()),

-- 冰魄碑林（16108）专属事件
(71400000001610801, 'SIG_16108_MID', '冰魄碑文', 16108, 'GATHER',
 '[{"code":"COPY_INSCRIPTION","risk":0,"label":"抄录碑文","reward":{"exp":50,"items":[{"code":"SPIRIT_HERB","quantity":4}]}},{"code":"SKIP_INSCRIPTION","risk":0,"label":"跳过此碑","reward":{"exp":20}}]',
 'MID', 20, '碑林深处刻着一段寒冰法诀，你抄录下来，或许日后能用上。', 1, UTC_TIMESTAMP()),

-- 雷劫试坛（16207）专属事件
(71400000001620701, 'SIG_16207_MID', '劫雷残片', 16207, 'GATHER',
 '[{"code":"EXTRACT_CRYSTAL","risk":0,"label":"取下晶石","reward":{"exp":50,"items":[{"code":"SPIRIT_HERB","quantity":4}]}},{"code":"LEAVE_CRYSTAL","risk":0,"label":"保持原状","reward":{"exp":20}}]',
 'MID', 20, '试坛中央的巨石上镶嵌着一块紫色晶石，似乎是雷劫凝聚而成，你小心取下。', 1, UTC_TIMESTAMP()),

-- 虚潮观星台（16311）专属事件
(71400000001631101, 'SIG_16311_MID', '星图碎片', 16311, 'GATHER',
 '[{"code":"RUBBING_STARMAP","risk":0,"label":"拓印星图","reward":{"exp":50,"items":[{"code":"SPIRIT_HERB","quantity":4}]}},{"code":"IGNORE_STARMAP","risk":0,"label":"不予理会","reward":{"exp":20}}]',
 'MID', 20, '观星台的石板上刻着半幅星图，你拓印下来，感觉对修行有所启发。', 1, UTC_TIMESTAMP()),

-- 阴司藏卷楼（16409）专属事件
(71400000001640901, 'SIG_16409_DEEP', '阴司古卷', 16409, 'GATHER',
 '[{"code":"READ_SCROLLS","risk":0,"label":"翻阅卷宗","reward":{"exp":60,"items":[{"code":"SPIRIT_HERB","quantity":5}]}},{"code":"LEAVE_SCROLLS","risk":0,"label":"匆匆离开","reward":{"exp":25}}]',
 'DEEP', 20, '藏卷楼深处卷宗似记着灵材来历，你翻阅一番，记下了几个有用的信息。', 1, UTC_TIMESTAMP())

ON DUPLICATE KEY UPDATE id=id;
