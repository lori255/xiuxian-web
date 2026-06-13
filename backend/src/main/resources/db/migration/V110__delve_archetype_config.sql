-- 探幽产出原型:全局映射、默认与各原型参数。全部走 game_config,经 GM 配置工作流可改。
-- 加宽 config_value:node_type→原型 映射等"映射型"配置会随 node_type 增多而变长,255 过窄。
ALTER TABLE game_config MODIFY COLUMN config_value VARCHAR(1024) NOT NULL;

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('world.delve.archetype.default', 'STEADY', '探幽默认产出原型', 1),
    ('world.delve.archetype.node_type_map',
     'HERB_FIELD=STEADY,FIELD=STEADY,MARSH=STEADY,MINE=STEADY,ICE_FIELD=STEADY,FOREST=JACKPOT,BEAST_DEN=JACKPOT,WASTELAND=JACKPOT,VOLCANO=JACKPOT,THUNDER=JACKPOT,ABYSS=JACKPOT,REEF=JACKPOT,RUINS=SET_COLLECT,NECROPOLIS=SET_COLLECT,STAR_SEA=SET_COLLECT,VOID_RIFT=SET_COLLECT,SKY_CITY=MILESTONE',
     'node_type→探幽产出原型 映射', 1),
    ('world.delve.jackpot.yield', '100,100,95,90,90', '搏稀有原型当日衰减曲线', 1),
    ('world.delve.jackpot.rare_chance_percent', '8', '搏稀有原型稀有位基础概率(%)', 1),
    ('world.delve.jackpot.rare_stone_per_depth', '30', '搏稀有稀有位每层灵石系数', 1),
    ('world.delve.milestone.yield', '100,60,40,40,40', '进度原型当日衰减曲线', 1),
    ('world.delve.dynamic.yield', '100,90,80,70,70', '灵机波动原型当日衰减曲线', 1),
    ('world.delve.dynamic.sky_bonus_percent', '20', '灵机波动原型天象顺时产出加成上限(%)', 1),
    ('world.delve.set_collect.yield', '100,90,80,70,70', '集碎片原型当日衰减曲线', 1),
    ('world.delve.set_collect.fragment_weekly_cap', '30', '集碎片原型碎片本周获取上限', 1),
    ('world.delve.mine.cave_in_percent', '18', '矿洞塌方修饰触发概率(%)', 1)
ON DUPLICATE KEY UPDATE description = VALUES(description), enabled = VALUES(enabled);
