INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8075, 'SECT_MINE_SWORD_BLANK_KEEPER', '矿槽归宗', 'RARE', JSON_OBJECT('attack', 2, 'mp', 6), '完成宗门矿槽校验并交回剑坯样本', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8175, 'SECT_MINE_SWORD_BLANK_DONE', '矿槽归宗', 'SECT_CONTRIBUTION', JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 54, 'detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_BLANK')), JSON_OBJECT('exp', 205, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'SECT_MINE_SWORD_BLANK_KEEPER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
