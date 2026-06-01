INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7053,
        'MINE_SWORD_BLANK_SLOT',
        2007,
        '剑坯矿槽',
        'GATHER',
        '矿道旧槽里还卡着几段粗糙剑坯，黑铁矿气和残碑剑意被压在同一道槽痕中。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SORT_SWORD_BLANKS', 'label', '筛拣剑坯', 'risk', 12, 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2)))),
            JSON_OBJECT('code', 'PRY_SHARP_FRAGMENT', 'label', '撬出锋意碎片', 'risk', 26, 'reward', JSON_OBJECT('exp', 145, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
        ),
        7,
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
