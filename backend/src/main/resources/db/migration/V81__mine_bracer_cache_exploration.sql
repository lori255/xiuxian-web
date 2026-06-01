INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7050,
        'MINE_BRACER_CACHE',
        2007,
        '护脉残匣',
        'GATHER',
        '矿道侧壁嵌着一只震裂的旧匣，里面压着护腕内衬、铁脉心碎粒和一小包脉纹石砂。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'REFIT_BRACER_LINING', 'label', '重整护腕内衬', 'risk', 14, 'reward', JSON_OBJECT('exp', 105, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1)))),
            JSON_OBJECT('code', 'PRY_VEIN_CORE', 'label', '撬取铁脉心', 'risk', 24, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))))
        ),
        6,
        1
    )
ON DUPLICATE KEY UPDATE
    code = VALUES(code),
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);
