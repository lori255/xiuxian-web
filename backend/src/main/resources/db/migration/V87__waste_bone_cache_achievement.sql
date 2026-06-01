INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8053,
        'BONE_CACHE_BREAKER',
        '焦骨匣手',
        'UNCOMMON',
        JSON_OBJECT('defense', 2, 'hp', 10),
        '在炎荒外缘焦骨藏匣中取出焦骨板',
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
        8153,
        'WASTE_BONE_CACHE_OPENED',
        '焦板入匣',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'WASTE_BONE_CACHE', 'choice', 'OPEN_CACHE', 'rewardItem', 'SCORCHED_BONE_PLATE', 'success', 'true')),
        JSON_OBJECT('exp', 200, 'spiritStone', 52, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))),
        'BONE_CACHE_BREAKER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
