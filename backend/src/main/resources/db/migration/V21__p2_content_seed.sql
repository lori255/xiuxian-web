INSERT INTO event_chain_template (id, code, name, region_tag, terrain_tag, route_tags_json, min_realm, max_steps, trigger_json, linked_systems_json, enabled)
VALUES
    (9103, 'MINE_VEIN_DISPUTE', '矿脉归属', 'RESOURCE', 'mountain', JSON_ARRAY('炼器', '宗门'), 'QI_REFINING', 3, JSON_OBJECT('specialLocation', 'MINE', 'resourceTag', '矿石'), JSON_ARRAY('exploration', 'sect', 'market'), 1),
    (9104, 'WATER_MARKET_RUMOR', '水泽行商', 'MARKET', 'water', JSON_ARRAY('交涉', '坊市'), 'QI_REFINING', 3, JSON_OBJECT('resourceTag', '水系材料'), JSON_ARRAY('exploration', 'market', 'social'), 1),
    (9105, 'WASTELAND_BEAST_HUNT', '荒原兽踪', 'BATTLE', 'wasteland', JSON_ARRAY('体修', '战斗'), 'QI_REFINING', 3, JSON_OBJECT('encounterTag', '荒原凶兽'), JSON_ARRAY('exploration', 'battle', 'sect'), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_tag = VALUES(region_tag),
    terrain_tag = VALUES(terrain_tag),
    route_tags_json = VALUES(route_tags_json),
    min_realm = VALUES(min_realm),
    max_steps = VALUES(max_steps),
    trigger_json = VALUES(trigger_json),
    linked_systems_json = VALUES(linked_systems_json),
    enabled = VALUES(enabled);

INSERT INTO event_step_template (id, chain_code, step_index, title, content, choices_json, outcome_json)
VALUES
    (9207, 'MINE_VEIN_DISPUTE', 1, '辨认矿脉', '山壁裂隙里有灵矿微光，但旁边也留着别宗修士的旧标记。', JSON_ARRAY(
        JSON_OBJECT('code', 'TRACE_VEIN', 'label', '沿矿脉走势勘探', 'risk', 10, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'REPORT_SECT', 'label', '先回宗门备案', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect')
    ), JSON_OBJECT('clue', '矿脉支线通向山腹', 'linked', JSON_ARRAY('sect', 'market'))),
    (9208, 'MINE_VEIN_DISPUTE', 2, '山腹界碑', '半埋的界碑记录着旧日采矿权，擦去尘土后仍能看到灵纹。', JSON_ARRAY(
        JSON_OBJECT('code', 'COPY_STELE', 'label', '拓印界碑纹路', 'risk', 6, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 55)),
        JSON_OBJECT('code', 'GATHER_ORE', 'label', '采下一袋矿石样本', 'risk', 18, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 65, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SMALL_SPIRIT_STONE_POUCH', 'quantity', 1))))
    ), JSON_OBJECT('clue', '界碑纹路可作为宗门资源凭据', 'linked', JSON_ARRAY('sect'))),
    (9209, 'MINE_VEIN_DISPUTE', 3, '归宗定脉', '矿石样本和界碑拓片足以提交宗门，也能带去坊市试探行情。', JSON_ARRAY(
        JSON_OBJECT('code', 'SECT_RESOURCE', 'label', '提交宗门资源点', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect', 'reward', JSON_OBJECT('spiritStone', 20)),
        JSON_OBJECT('code', 'MARKET_ORE', 'label', '查看矿石行情', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('spiritStone', 24))
    ), JSON_OBJECT('clue', '矿脉归属和行情已记录', 'linked', JSON_ARRAY('sect', 'market'))),
    (9210, 'WATER_MARKET_RUMOR', 1, '渡口传价', '水泽边的行商正在压价收购灵贝，言语间提到坊市有人高价求水系材料。', JSON_ARRAY(
        JSON_OBJECT('code', 'ASK_PRICE', 'label', '打听真实收购价', 'risk', 4, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'GATHER_SHELL', 'label', '先采一批灵贝', 'risk', 12, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 10))
    ), JSON_OBJECT('clue', '水系材料在坊市有短期需求', 'linked', JSON_ARRAY('market', 'social'))),
    (9211, 'WATER_MARKET_RUMOR', 2, '压价试探', '行商愿意透露买家线索，但要求你证明这批材料确有灵性。', JSON_ARRAY(
        JSON_OBJECT('code', 'SHOW_SAMPLE', 'label', '展示灵贝样本', 'risk', 5, 'effect', 'MARKET', 'routeTarget', '/market'),
        JSON_OBJECT('code', 'SHARE_RUMOR', 'label', '整理成宗门情报', 'risk', 0, 'effect', 'CLUE', 'routeTarget', '/social')
    ), JSON_OBJECT('clue', '买家偏好新鲜水系材料', 'linked', JSON_ARRAY('market', 'social'))),
    (9212, 'WATER_MARKET_RUMOR', 3, '行情成卡', '你把渡口价格、买家偏好和采集地点整理成一张可分享的行情卡。', JSON_ARRAY(
        JSON_OBJECT('code', 'GO_MARKET', 'label', '前往坊市看行情', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('spiritStone', 18)),
        JSON_OBJECT('code', 'GO_SOCIAL', 'label', '分享到社交频道', 'risk', 0, 'effect', 'CLUE', 'routeTarget', '/social', 'reward', JSON_OBJECT('exp', 50))
    ), JSON_OBJECT('clue', '水泽行情卡已生成', 'linked', JSON_ARRAY('market', 'social'))),
    (9213, 'WASTELAND_BEAST_HUNT', 1, '骨沙足印', '炎荒地的骨沙被踩出深坑，足印里还残留着灼热灵息。', JSON_ARRAY(
        JSON_OBJECT('code', 'TRACK_BEAST', 'label', '追踪荒原凶兽', 'risk', 18, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'SET_MARKER', 'label', '标记危险地带', 'risk', 4, 'effect', 'SECT', 'routeTarget', '/sect')
    ), JSON_OBJECT('clue', '凶兽向干涸河床移动', 'linked', JSON_ARRAY('battle', 'sect'))),
    (9214, 'WASTELAND_BEAST_HUNT', 2, '干涸河床', '河床裂隙中散着兽骨和焦痕，适合布置简易伏击。', JSON_ARRAY(
        JSON_OBJECT('code', 'SET_AMBUSH', 'label', '布置伏击点', 'risk', 12, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 55)),
        JSON_OBJECT('code', 'RETREAT_REPORT', 'label', '回宗门请求清剿', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect')
    ), JSON_OBJECT('clue', '伏击点已就绪', 'linked', JSON_ARRAY('battle', 'sect'))),
    (9215, 'WASTELAND_BEAST_HUNT', 3, '兽影入伏', '荒原凶兽踏入伏击圈，若准备不足也可以先把清剿线索交给宗门。', JSON_ARRAY(
        JSON_OBJECT('code', 'BATTLE_BEAST', 'label', '进入斗法准备', 'risk', 28, 'effect', 'BATTLE', 'routeTarget', '/battle?npc=3004&sourceType=EVENT_CHAIN&sourceName=荒原兽踪'),
        JSON_OBJECT('code', 'SECT_HUNT', 'label', '发布宗门清剿线索', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect', 'reward', JSON_OBJECT('spiritStone', 16))
    ), JSON_OBJECT('clue', '荒原清剿线索已成形', 'linked', JSON_ARRAY('battle', 'sect')))
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    content = VALUES(content),
    choices_json = VALUES(choices_json),
    outcome_json = VALUES(outcome_json);

INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_tile_rule_json, entry_cost_json, step_count, drop_table_json, first_clear_reward_json, enabled)
VALUES
    (9303, 'MINE_HEART_REALM', '灵矿心窟', 'QI_REFINING', JSON_OBJECT('specialLocation', 'MINE', 'terrain', 'mountain'), JSON_OBJECT('spiritStone', 18), 3, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '听矿辨脉', 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 8)),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '避开塌方', 'reward', JSON_OBJECT('exp', 55, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SMALL_SPIRIT_STONE_POUCH', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BOSS', 'title', '矿心灵傀', 'reward', JSON_OBJECT('exp', 95, 'spiritStone', 30))
    ), JSON_OBJECT('exp', 140, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BONE_TEMPERING_POWDER', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_realm = VALUES(min_realm),
    entrance_tile_rule_json = VALUES(entrance_tile_rule_json),
    entry_cost_json = VALUES(entry_cost_json),
    step_count = VALUES(step_count),
    drop_table_json = VALUES(drop_table_json),
    first_clear_reward_json = VALUES(first_clear_reward_json),
    enabled = VALUES(enabled);
