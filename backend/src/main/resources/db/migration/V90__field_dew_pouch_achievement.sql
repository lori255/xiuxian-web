INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8054,
        'FIELD_DEW_KEEPER',
        '清露匣手',
        'COMMON',
        JSON_OBJECT('mp', 6, 'defense', 1),
        '在灵田清露药囊中稳火调出清灵丹',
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
        8154,
        'FIELD_DEW_POUCH_STABILIZED',
        '清露成丹',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'FIELD_DEW_POUCH', 'choice', 'STABILIZE_CLEAR_PILL', 'rewardItem', 'CLEAR_TOXIN_PILL', 'success', 'true')),
        JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 1))),
        'FIELD_DEW_KEEPER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
