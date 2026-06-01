INSERT INTO event_chain_template (id, code, name, region_tag, terrain_tag, route_tags_json, min_realm, max_steps, trigger_json, linked_systems_json, enabled)
VALUES
    (
        9122,
        'MINE_SWORD_TRIAL_DOSSIER',
        '矿槽试剑卷宗',
        'MARKET',
        'town',
        JSON_ARRAY('筑基', '矿槽', '坊市'),
        'FOUNDATION',
        2,
        JSON_OBJECT('specialLocation', 'TOWN', 'resourceTag', '交易'),
        JSON_ARRAY('exploration', 'market', 'achievement'),
        1
    )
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
    (
        9231,
        'MINE_SWORD_TRIAL_DOSSIER',
        1,
        '卷宗核价',
        '青云坊器摊拿到宗门复核后的试剑记录，正在对照黑铁矿气、遗迹剑片和温锋剑回炉损耗。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'COMPARE_ORE_LEDGER', 'label', '核对黑铁矿账', 'risk', 0, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 95, 'spiritStone', 20)),
            JSON_OBJECT('code', 'SET_ASIDE_FRAGMENT_NOTE', 'label', '留下剑片残注', 'risk', 4, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
        ),
        JSON_OBJECT('clue', '试剑回炉记录已和坊市矿价对上', 'linked', JSON_ARRAY('market', 'achievement'))
    ),
    (
        9232,
        'MINE_SWORD_TRIAL_DOSSIER',
        2,
        '试剑成卷',
        '器摊把宗门复核、矿槽残影和回炉耗材抄成一份薄卷，后续修士可以按卷宗补齐温锋剑材料。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'FILE_TRIAL_DOSSIER', 'label', '归档试剑卷宗', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('exp', 125, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
            JSON_OBJECT('code', 'SEND_COPY_TO_SECT', 'label', '送回宗门备份', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect', 'reward', JSON_OBJECT('exp', 115, 'spiritStone', 24))
        ),
        JSON_OBJECT('clue', '矿槽试剑卷宗已归档，可支撑后续材料补给', 'linked', JSON_ARRAY('market', 'sect'))
    )
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    content = VALUES(content),
    choices_json = VALUES(choices_json),
    outcome_json = VALUES(outcome_json);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8083,
        'MINE_SWORD_TRIAL_DOSSIER_KEEPER',
        '试剑成卷',
        'RARE',
        JSON_OBJECT('attack', 1, 'defense', 1, 'mp', 6),
        '完成矿槽试剑卷宗归档，把试剑回炉记录接回坊市材料循环',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (
        8183,
        'MINE_SWORD_TRIAL_DOSSIER_FILED',
        '试剑成卷',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('chainCode', 'MINE_SWORD_TRIAL_DOSSIER', 'choice', 'FILE_TRIAL_DOSSIER', 'effect', 'MARKET', 'status', 'COMPLETED')),
        JSON_OBJECT('exp', 210, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
        'MINE_SWORD_TRIAL_DOSSIER_KEEPER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
