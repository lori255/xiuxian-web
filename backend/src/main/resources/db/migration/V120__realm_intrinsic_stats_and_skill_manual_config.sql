-- 境界解耦二期：把"每境界一个值"的硬编码迁出代码。
-- A) 境界固有强度（结伴狩猎基础奖励、本命法宝阶数上限）入 realm_template 新列——
--    属于"境界本身的强度曲线"，加新境界=在 realm_template 填这几列即可。
-- B) 功法玉简子系统的按境界参数入 game_config（沿用 equipment.*.<REALM> 既有约定）——
--    属于子系统调参，运营可热调，且不污染 realm_template。
-- 可由境界序号推导的（宗门等级、排序基数、玉简池 code、稀有度阶梯）改为代码公式，不入库。

-- ===== A. realm_template 境界固有强度列 =====
ALTER TABLE realm_template
    ADD COLUMN hunt_base_exp BIGINT NOT NULL DEFAULT 0 COMMENT '结伴狩猎该境界敌人基础修为奖励',
    ADD COLUMN hunt_base_stone BIGINT NOT NULL DEFAULT 0 COMMENT '结伴狩猎该境界敌人基础灵石奖励',
    ADD COLUMN natal_max_stage INT NOT NULL DEFAULT 10 COMMENT '该境界本命法宝可锻造的最大阶数';

UPDATE realm_template SET hunt_base_exp = 60,  hunt_base_stone = 45,  natal_max_stage = 2  WHERE code = 'QI_REFINING';
UPDATE realm_template SET hunt_base_exp = 120, hunt_base_stone = 90,  natal_max_stage = 4  WHERE code = 'FOUNDATION';
UPDATE realm_template SET hunt_base_exp = 300, hunt_base_stone = 220, natal_max_stage = 7  WHERE code = 'GOLDEN_CORE';
UPDATE realm_template SET hunt_base_exp = 600, hunt_base_stone = 450, natal_max_stage = 10 WHERE code = 'NASCHANT_SOUL';

-- ===== B. 功法玉简子系统按境界参数 =====
INSERT INTO game_config (config_key, config_value, description, enabled) VALUES
    -- 宗门商店：兑换该境界功法玉简的贡献基数（特殊功法[被动/控制]翻倍由代码处理）
    ('skill.manual.sect_contribution_base.QI_REFINING',  '120', '练气功法玉简宗门贡献基数', 1),
    ('skill.manual.sect_contribution_base.FOUNDATION',   '260', '筑基功法玉简宗门贡献基数', 1),
    ('skill.manual.sect_contribution_base.GOLDEN_CORE',  '520', '金丹功法玉简宗门贡献基数', 1),
    ('skill.manual.sect_contribution_base.NASCHANT_SOUL','900', '元婴功法玉简宗门贡献基数', 1),
    -- 坊市/掉落池：该境界玉简出现概率（%）
    ('skill.manual.pool_chance_percent.QI_REFINING',  '30', '练气功法玉简出现概率(%)', 1),
    ('skill.manual.pool_chance_percent.FOUNDATION',   '18', '筑基功法玉简出现概率(%)', 1),
    ('skill.manual.pool_chance_percent.GOLDEN_CORE',  '8',  '金丹功法玉简出现概率(%)', 1),
    ('skill.manual.pool_chance_percent.NASCHANT_SOUL','3',  '元婴功法玉简出现概率(%)', 1),
    -- 池内稀有度权重
    ('skill.manual.rarity_weight.QI_REFINING',  '40', '练气功法玉简稀有度权重', 1),
    ('skill.manual.rarity_weight.FOUNDATION',   '18', '筑基功法玉简稀有度权重', 1),
    ('skill.manual.rarity_weight.GOLDEN_CORE',  '6',  '金丹功法玉简稀有度权重', 1),
    ('skill.manual.rarity_weight.NASCHANT_SOUL','2',  '元婴功法玉简稀有度权重', 1),
    -- 世界掉落：该境界玉简挂在哪个地标节点 + 掉落权重
    ('skill.manual.world_node_code.QI_REFINING',  'OUTER_SECT_HILL_NODE', '练气功法玉简世界掉落节点', 1),
    ('skill.manual.world_node_code.FOUNDATION',   'ANCIENT_RUINS_NODE',   '筑基功法玉简世界掉落节点', 1),
    ('skill.manual.world_node_code.GOLDEN_CORE',  'CORE_LIGHT_DAIS_NODE', '金丹功法玉简世界掉落节点', 1),
    ('skill.manual.world_node_code.NASCHANT_SOUL','CORE_LIGHT_DAIS_NODE', '元婴功法玉简世界掉落节点', 1),
    ('skill.manual.world_drop_weight.QI_REFINING',  '4', '练气功法玉简世界掉落权重', 1),
    ('skill.manual.world_drop_weight.FOUNDATION',   '2', '筑基功法玉简世界掉落权重', 1),
    ('skill.manual.world_drop_weight.GOLDEN_CORE',  '1', '金丹功法玉简世界掉落权重', 1),
    ('skill.manual.world_drop_weight.NASCHANT_SOUL','1', '元婴功法玉简世界掉落权重', 1)
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
