INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8088, 'MINE_SWORD_DOSSIER_SIGIL_WEARER', '佩印稳卷', 'RARE', JSON_OBJECT('defense', 1, 'mp', 8), '首次佩戴试剑校样剑印，把校样卷宗的剑意稳入护符位', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8188, 'MINE_SWORD_DOSSIER_SIGIL_EQUIPPED', '佩印稳卷', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'MINE_SWORD_DOSSIER_SIGIL')), JSON_OBJECT('exp', 190, 'spiritStone', 48), 'MINE_SWORD_DOSSIER_SIGIL_WEARER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
