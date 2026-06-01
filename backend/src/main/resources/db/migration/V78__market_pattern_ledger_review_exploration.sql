INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7049,
        'MARKET_PATTERN_LEDGER_REVIEW',
        2001,
        '墨账复核',
        'MERCHANT',
        '青云坊墨铺按新归档的丹纹墨账拆出几张小票，正请过路修士复核潮墨、残拓和符摊用量是否对得上。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'RECHECK_LEDGER_LINES', 'label', '复核墨账小票', 'risk', 0, 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 30)),
            JSON_OBJECT('code', 'BUY_LEDGER_INK_SAMPLE', 'label', '按账价取一份墨样', 'costSpiritStone', 38, 'risk', 0, 'reward', JSON_OBJECT('exp', 118, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
        ),
        4,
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
SET source_text = '清溪渡口、青云坊墨价、青云墨账复核、潮舟劫修、制符配方'
WHERE code = 'BRINE_SPIRIT_INK';
