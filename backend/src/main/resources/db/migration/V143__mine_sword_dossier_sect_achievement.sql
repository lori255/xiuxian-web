INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8085,
        'SECT_MINE_SWORD_DOSSIER_SCRIBE',
        '卷宗抄手',
        'RARE',
        JSON_OBJECT('defense', 1, 'mp', 7),
        '在宗门抄录矿槽试剑卷宗，把温锋剑记录留作后续弟子校验样本',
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
        8185,
        'SECT_MINE_SWORD_DOSSIER_COPIED',
        '卷宗抄录',
        'SECT_CONTRIBUTION',
        JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 60, 'detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_DOSSIER_COPY')),
        JSON_OBJECT('exp', 205, 'spiritStone', 52, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
        'SECT_MINE_SWORD_DOSSIER_SCRIBE',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
