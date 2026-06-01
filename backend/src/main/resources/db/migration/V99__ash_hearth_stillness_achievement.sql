INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8061,
        'ASH_HEARTH_STEWARD',
        '熔窟守息',
        'RARE',
        JSON_OBJECT('mp', 15, 'defense', 2),
        '完成熔窟定息长期派遣',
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
        8161,
        'ASH_HEARTH_STILLED',
        '熔息入定',
        'LONG_TASK',
        JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'ASH_HEARTH_STILLNESS_180M')),
        JSON_OBJECT('exp', 230, 'spiritStone', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1))),
        'ASH_HEARTH_STEWARD',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
