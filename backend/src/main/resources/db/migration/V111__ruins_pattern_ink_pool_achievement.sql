INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8064,
        'PATTERN_INK_POOL_KEEPER',
        '浅池撇墨',
        'RARE',
        JSON_OBJECT('mp', 12, 'defense', 2),
        '在金丹照影台侧面的墨纹浅池撇取墨纹灵液',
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
        8164,
        'RUINS_PATTERN_INK_POOL_SKIMMED',
        '浅池入墨',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'RUINS_PATTERN_INK_POOL', 'choice', 'SKIM_PATTERN_INK', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')),
        JSON_OBJECT('exp', 285, 'spiritStone', 74, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'PATTERN_INK_POOL_KEEPER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
