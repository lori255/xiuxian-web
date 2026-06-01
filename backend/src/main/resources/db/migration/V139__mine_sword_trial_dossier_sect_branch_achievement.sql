INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8084,
        'MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST',
        '试剑留档',
        'RARE',
        JSON_OBJECT('defense', 1, 'mp', 6),
        '把矿槽试剑卷宗备份送回宗门，方便后续弟子复核温锋剑记录',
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
        8184,
        'MINE_SWORD_TRIAL_DOSSIER_ARCHIVED',
        '试剑留档',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('chainCode', 'MINE_SWORD_TRIAL_DOSSIER', 'choice', 'SEND_COPY_TO_SECT', 'effect', 'SECT', 'status', 'COMPLETED')),
        JSON_OBJECT('exp', 185, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
        'MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
