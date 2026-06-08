-- 修行路线配置化：扩展 path_template 表
-- 用于替代硬编码的路线提示文本和特性描述

ALTER TABLE path_template
    ADD COLUMN battle_hints_json TEXT COMMENT '战斗准备提示JSON数组',
    ADD COLUMN exploration_hints_json TEXT COMMENT '探索偏好提示JSON数组',
    ADD COLUMN bonus_description VARCHAR(255) DEFAULT '' COMMENT '加成描述文本',
    ADD COLUMN recommended_actions_json TEXT COMMENT '推荐行动JSON数组';

-- 为现有路线设置配置数据
UPDATE path_template SET
    battle_hints_json = JSON_ARRAY(
        '剑修路线：优先装配高伤害功法',
        '破敌先发，灵力集中投放在单次攻击上',
        '战前确保灵力充足，剑意爆发依赖高灵力上限'
    ),
    exploration_hints_json = JSON_ARRAY(
        '剑修擅长破阵，优先选择遗迹和秘境',
        '对山林和矿脉适应性一般，建议快速通过'
    ),
    bonus_description = '攻击+15%, 剑类装备效果+20%',
    recommended_actions_json = JSON_ARRAY('BREAK_ARRAY', 'BATTLE', 'ENTER_LOCATION')
WHERE code = 'SWORD';

UPDATE path_template SET
    battle_hints_json = JSON_ARRAY(
        '体修路线：可考虑守势承伤，换取稳定站场',
        '气血值是核心，防御与持久战能力更强',
        '不惧消耗战，适合对抗高攻敌人'
    ),
    exploration_hints_json = JSON_ARRAY(
        '体修适合长时间探索，耐力充足',
        '在危险区域有更高生存率'
    ),
    bonus_description = '生命+20%, 防御+15%',
    recommended_actions_json = JSON_ARRAY('GATHER', 'SCOUT', 'EXPLORE')
WHERE code = 'BODY';

UPDATE path_template SET
    battle_hints_json = JSON_ARRAY(
        '丹修路线：战前准备恢复丹药和增益丹',
        '战中可通过丹药快速回复或提升战力',
        '丹毒管理是关键，避免过度依赖丹药'
    ),
    exploration_hints_json = JSON_ARRAY(
        '丹修适合采集灵草，炼制丹药',
        '推荐探索药田和灵草丰富的区域'
    ),
    bonus_description = '丹药效果+25%, 炼丹成功率+10%',
    recommended_actions_json = JSON_ARRAY('GATHER', 'USE_ITEM', 'ALCHEMY')
WHERE code = 'ALCHEMY';

UPDATE path_template SET
    battle_hints_json = JSON_ARRAY(
        '法修路线：关注灵力余量，法术输出依赖灵力',
        '擅长范围攻击和控制，适合对付多敌',
        '战前准备回灵丹药和法力护符'
    ),
    exploration_hints_json = JSON_ARRAY(
        '法修在灵气充沛的区域战力更强',
        '推荐探索高灵气密度的节点'
    ),
    bonus_description = '灵力+20%, 法术伤害+15%',
    recommended_actions_json = JSON_ARRAY('BATTLE', 'BREAK_ARRAY', 'CULTIVATE')
WHERE code = 'SPELL';

UPDATE path_template SET
    battle_hints_json = JSON_ARRAY(
        '器修路线：装备品质和强化等级直接影响战力',
        '战前检查装备耐久和强化等级',
        '擅长使用法宝和阵盘，准备充足的器具'
    ),
    exploration_hints_json = JSON_ARRAY(
        '器修适合探索矿脉和遗迹',
        '推荐收集炼器材料和稀有矿石'
    ),
    bonus_description = '装备强化成功率+15%, 装备属性+10%',
    recommended_actions_json = JSON_ARRAY('GATHER', 'BREAK_ARRAY', 'FORGE')
WHERE code = 'ARTIFACT';

-- 为其他路线设置默认空配置
UPDATE path_template SET
    battle_hints_json = COALESCE(battle_hints_json, JSON_ARRAY()),
    exploration_hints_json = COALESCE(exploration_hints_json, JSON_ARRAY()),
    bonus_description = COALESCE(bonus_description, ''),
    recommended_actions_json = COALESCE(recommended_actions_json, JSON_ARRAY())
WHERE battle_hints_json IS NULL;
