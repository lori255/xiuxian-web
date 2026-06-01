INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7052,
        'FIELD_DEW_POUCH',
        2002,
        '清露药囊',
        'GATHER',
        '灵田水阵旁挂着几只收露药囊，里面的清露尚未入炉，适合直接调成低阶补给。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'FILTER_WARM_DEW', 'label', '滤出温玉露', 'risk', 6, 'reward', JSON_OBJECT('exp', 55, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1)))),
            JSON_OBJECT('code', 'STABILIZE_CLEAR_PILL', 'label', '稳火调清灵丹', 'risk', 18, 'reward', JSON_OBJECT('exp', 85, 'spiritStone', 12, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))))
        ),
        9,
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
