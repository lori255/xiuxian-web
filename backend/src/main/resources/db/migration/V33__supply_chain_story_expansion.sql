INSERT INTO event_chain_template (id, code, name, region_tag, terrain_tag, route_tags_json, min_realm, max_steps, trigger_json, linked_systems_json, enabled)
VALUES
    (9106, 'SUPPLY_LEDGER_ROUTE', '补给札记', 'MARKET', 'water', JSON_ARRAY('炼丹', '炼器', '制符'), 'QI_REFINING', 3, JSON_OBJECT('specialLocation', 'FERRY', 'resourceTag', '行商线索'), JSON_ARRAY('exploration', 'crafting', 'market', 'sect'), 1)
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
    (9216, 'SUPPLY_LEDGER_ROUTE', 1, '渡口听价', '清溪渡口的跑船人正在交换材料价目，你可以先记下最近最缺的补给。', JSON_ARRAY(
        JSON_OBJECT('code', 'LIST_PRICE', 'label', '记录补给价格', 'risk', 4, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'ASK_NEED', 'label', '问清当前最缺什么', 'risk', 2, 'effect', 'CLUE')
    ), JSON_OBJECT('clue', '温玉露和水灵贝在坊市都很抢手', 'linked', JSON_ARRAY('crafting', 'market'))),
    (9217, 'SUPPLY_LEDGER_ROUTE', 2, '匠铺试样', '你把两种常见配方原料交给坊市匠铺试作，换来的反馈决定后续该偏丹修还是炼器。', JSON_ARRAY(
        JSON_OBJECT('code', 'SHOW_DEW', 'label', '递上温玉露样本', 'risk', 6, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 55, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1)))),
        JSON_OBJECT('code', 'SHOW_SAND', 'label', '递上脉纹石砂样本', 'risk', 8, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))))
    ), JSON_OBJECT('clue', '匠铺愿意收购补给原料', 'linked', JSON_ARRAY('crafting', 'sect'))),
    (9218, 'SUPPLY_LEDGER_ROUTE', 3, '补给札记', '样本与价目都整理完毕，接下来可将补给札记带去宗门或坊市换取长期收益。', JSON_ARRAY(
        JSON_OBJECT('code', 'GO_SECT', 'label', '交给宗门记档', 'risk', 0, 'effect', 'SECT', 'routeTarget', '/sect', 'reward', JSON_OBJECT('spiritStone', 22)),
        JSON_OBJECT('code', 'GO_MARKET', 'label', '带回坊市出售', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 18))
    ), JSON_OBJECT('clue', '补给札记已成册', 'linked', JSON_ARRAY('market', 'sect')))
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    content = VALUES(content),
    choices_json = VALUES(choices_json),
    outcome_json = VALUES(outcome_json);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8020, 'LEDGER_KEEPER', '补给记档', 'UNCOMMON', JSON_OBJECT('mp', 6, 'attack', 1), '完成补给札记事件链', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8120, 'SUPPLY_LEDGER_CHAIN', '补给札记', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('chainCode', 'SUPPLY_LEDGER_ROUTE')), JSON_OBJECT('exp', 170, 'spiritStone', 40), 'LEDGER_KEEPER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
