INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7046,
        'RUINS_PATTERN_INK_POOL',
        2005,
        '墨纹浅池',
        'GATHER',
        '照影台侧面的碎石坑里积着一层淡黑灵液，潮灵墨气息和丹光余纹在水面上缓慢分开。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SKIM_PATTERN_INK', 'label', '撇取墨纹灵液', 'risk', 24, 'reward', JSON_OBJECT('exp', 185, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
            JSON_OBJECT('code', 'SETTLE_LIGHT_DUST', 'label', '沉降丹光细尘', 'risk', 30, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
        ),
        5,
        1
    ),
    (
        7047,
        'RUINS_SETTLED_CHARM_RUBBING',
        2005,
        '定佩拓痕',
        'CHANCE',
        '一块断碑背面留下了护符压过的浅痕，像是有人曾在这里用丹纹定佩校准过灵压回潮。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'RUB_SETTLED_CHARM_TRACE', 'label', '拓下定佩痕路', 'risk', 18, 'reward', JSON_OBJECT('exp', 195, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
            JSON_OBJECT('code', 'FOLLOW_RETURNING_PRESSURE', 'label', '顺着回压推演', 'risk', 36, 'reward', JSON_OBJECT('exp', 235, 'spiritStone', 58))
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
