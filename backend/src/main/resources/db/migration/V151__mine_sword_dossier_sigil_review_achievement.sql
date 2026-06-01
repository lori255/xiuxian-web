INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8089,
        'MINE_SWORD_DOSSIER_SIGIL_REVIEWER',
        '复印校手',
        'RARE',
        JSON_OBJECT('defense', 1, 'mp', 9),
        '完成试剑剑印复校，把佩印后的黑铁矿账和咸灵墨痕重新对齐',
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
        8189,
        'MINE_SWORD_DOSSIER_SIGIL_REVIEWED',
        '剑印复校',
        'LONG_TASK',
        JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M')),
        JSON_OBJECT('exp', 235, 'spiritStone', 62, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'MINE_SWORD_DOSSIER_SIGIL_REVIEWER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
