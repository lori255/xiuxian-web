INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8072, 'CORE_LIGHT_SWORD_WIELDER', '丹光执锋', 'RARE', JSON_OBJECT('attack', 2, 'mp', 8), '首次装备丹光小剑收束金丹剑芒', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8172, 'CORE_LIGHT_SWORD_EQUIPPED', '丹光执锋', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'CORE_LIGHT_SWORD')), JSON_OBJECT('exp', 210, 'spiritStone', 52), 'CORE_LIGHT_SWORD_WIELDER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
