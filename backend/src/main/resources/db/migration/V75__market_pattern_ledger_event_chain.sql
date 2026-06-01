INSERT INTO world_tile (id, x, y, region_id, terrain_type, spirit_density, risk_level, special_location_type, special_location_code, resource_tags_json, encounter_tags_json)
VALUES
    (
        9301,
        -10,
        -10,
        2001,
        'town',
        48,
        1,
        'TOWN',
        'QINGYUN_MARKET',
        JSON_ARRAY('交易', '丹纹墨价', '行商线索'),
        JSON_ARRAY()
    )
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    terrain_type = VALUES(terrain_type),
    spirit_density = VALUES(spirit_density),
    risk_level = VALUES(risk_level),
    special_location_type = VALUES(special_location_type),
    special_location_code = VALUES(special_location_code),
    resource_tags_json = VALUES(resource_tags_json),
    encounter_tags_json = VALUES(encounter_tags_json);

UPDATE map_node
SET anchor_tile_id = 9301,
    resource_tags_json = JSON_ARRAY('交易', '丹纹墨价', '行商线索'),
    description = '东荒外围最稳定的散修坊市，适合买卖补给、核对丹纹墨价、打听地志和接触委托。'
WHERE code = 'QINGYUN_MARKET';

INSERT INTO event_chain_template (id, code, name, region_tag, terrain_tag, route_tags_json, min_realm, max_steps, trigger_json, linked_systems_json, enabled)
VALUES
    (
        9109,
        'MARKET_PATTERN_LEDGER',
        '青云墨账',
        'MARKET',
        'town',
        JSON_ARRAY('坊市', '丹纹', '交易'),
        'QI_REFINING',
        3,
        JSON_OBJECT('specialLocation', 'TOWN', 'resourceTag', '丹纹墨价'),
        JSON_ARRAY('exploration', 'market', 'crafting', 'achievement'),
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
        9228,
        'MARKET_PATTERN_LEDGER',
        1,
        '墨铺听账',
        '青云坊墨铺门口挂着新改的窄木牌，清溪咸灵墨和照影丹纹残拓被列在同一栏。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'COPY_INK_PRICE', 'label', '抄下潮墨价目', 'risk', 0, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 70, 'spiritStone', 12)),
            JSON_OBJECT('code', 'ASK_PATTERN_DEMAND', 'label', '询问丹纹缺口', 'risk', 0, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 80))
        ),
        JSON_OBJECT('clue', '青云坊墨铺正在收集丹纹潮墨行情', 'linked', JSON_ARRAY('market', 'crafting'))
    ),
    (
        9229,
        'MARKET_PATTERN_LEDGER',
        2,
        '残拓核验',
        '墨铺掌柜递来一张照影台外围的残拓，要求把墨色、纹路和清溪潮气逐项对照。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'VERIFY_RUBBING', 'label', '核验丹纹残拓', 'risk', 4, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 90, 'spiritStone', 18)),
            JSON_OBJECT('code', 'SET_ASIDE_INK_SAMPLE', 'label', '留下一份墨样', 'risk', 6, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 95, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
        ),
        JSON_OBJECT('clue', '残拓确认了丹纹潮墨可用于护符复描', 'linked', JSON_ARRAY('crafting', 'achievement'))
    ),
    (
        9230,
        'MARKET_PATTERN_LEDGER',
        3,
        '墨账交割',
        '价目、残拓和墨样已经对齐，墨铺愿把这份墨账记入青云坊小册，供后续修士照价取材。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'FILE_PATTERN_LEDGER', 'label', '归档丹纹墨账', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('exp', 115, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
            JSON_OBJECT('code', 'SEND_TO_TALISMAN_STALL', 'label', '送去符摊试墨', 'risk', 4, 'effect', 'REWARD', 'routeTarget', '/professions', 'reward', JSON_OBJECT('exp', 125, 'spiritStone', 16))
        ),
        JSON_OBJECT('clue', '青云坊丹纹墨账已归档，可支撑后续换墨与制符', 'linked', JSON_ARRAY('market', 'crafting'))
    )
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    content = VALUES(content),
    choices_json = VALUES(choices_json),
    outcome_json = VALUES(outcome_json);
