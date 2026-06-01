INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8086,
        'MINE_SWORD_DOSSIER_PROOFREADER',
        '校卷执笔',
        'RARE',
        JSON_OBJECT('defense', 1, 'mp', 8),
        '完成试剑卷宗校样，把黑铁矿账和剑片残注校成可复用样本',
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
        8186,
        'MINE_SWORD_DOSSIER_PROOFED',
        '卷宗校样',
        'LONG_TASK',
        JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_DOSSIER_PROOFING_180M')),
        JSON_OBJECT('exp', 225, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
        'MINE_SWORD_DOSSIER_PROOFREADER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
