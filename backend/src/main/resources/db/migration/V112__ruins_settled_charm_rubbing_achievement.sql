INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (
        8065,
        'SETTLED_CHARM_RUBBING_KEEPER',
        '定佩拓痕',
        'RARE',
        JSON_OBJECT('mp', 14, 'defense', 2),
        '在金丹照影台拓下丹纹定佩留下的回压痕路',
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
        8165,
        'RUINS_SETTLED_CHARM_RUBBING_COPIED',
        '定佩留痕',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'RUINS_SETTLED_CHARM_RUBBING', 'choice', 'RUB_SETTLED_CHARM_TRACE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')),
        JSON_OBJECT('exp', 295, 'spiritStone', 76, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'SETTLED_CHARM_RUBBING_KEEPER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
