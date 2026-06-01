INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8052,
        'BRACER_CACHE_KEEPER',
        '护脉匣手',
        'UNCOMMON',
        JSON_OBJECT('defense', 2, 'hp', 8),
        '在黑石矿脉护脉残匣中撬取铁脉心',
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
        8152,
        'MINE_BRACER_CACHE_OPENED',
        '铁心入匣',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'MINE_BRACER_CACHE', 'choice', 'PRY_VEIN_CORE', 'rewardItem', 'IRON_VEIN_CORE', 'success', 'true')),
        JSON_OBJECT('exp', 180, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STONE_VEIN_SAND', 'quantity', 1))),
        'BRACER_CACHE_KEEPER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
