INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8066,
        'CORE_DAIS_PATROL_KEEPER',
        '台痕巡记',
        'RARE',
        JSON_OBJECT('mp', 12, 'defense', 2),
        '完成宗门金丹照影台台边痕路巡记',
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
        8166,
        'SECT_CORE_DAIS_PATROL_DONE',
        '台痕归宗',
        'SECT_CONTRIBUTION',
        JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 70, 'detail', JSON_OBJECT('taskCode', 'SECT_CORE_DAIS_PATROL')),
        JSON_OBJECT('exp', 260, 'spiritStone', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'CORE_DAIS_PATROL_KEEPER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
