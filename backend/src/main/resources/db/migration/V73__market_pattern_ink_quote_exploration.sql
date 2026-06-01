INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7048,
        'MARKET_PATTERN_INK_QUOTE',
        2001,
        '丹纹墨价',
        'MERCHANT',
        '青云坊的墨铺把清溪咸灵墨、照影丹纹残拓和近期回潮行情写在一张窄木牌上，懂行的修士可以用少量灵石换到可用材料。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CHECK_PATTERN_INK_QUOTE', 'label', '核对潮墨行情', 'risk', 0, 'reward', JSON_OBJECT('exp', 95, 'spiritStone', 22)),
            JSON_OBJECT('code', 'TRADE_FOR_PATTERN_INK', 'label', '换取一份潮墨', 'costSpiritStone', 32, 'risk', 0, 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
        ),
        6,
        1
    )
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

UPDATE item_template
SET source_text = '清溪渡口、青云坊墨价、潮舟劫修、制符配方'
WHERE code = 'BRINE_SPIRIT_INK';
