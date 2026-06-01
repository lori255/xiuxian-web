INSERT INTO skill (id, code, name, type, path_type, element, damage, mp_cost, cooldown, realm_required, passive_effect_json, upgrade_cost_json, enabled, description)
VALUES
    (1019, 'CORE_PATTERN_REFLOW', '丹纹回息', 'PASSIVE', 'TUNA', 'METAL', 0, 0, 0, 'GOLDEN_CORE', JSON_OBJECT('mp', 12, 'defense', 2, 'exploreRiskReduction', 2), JSON_OBJECT('learnExp', 820, 'learnSpiritStone', 205, 'upgradeExpBase', 285, 'upgradeSpiritStoneBase', 82), 1, '以定佩巡纹后的回压痕路反照金丹气机，装配后提升灵力、防御，并小幅降低探索风险。')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    path_type = VALUES(path_type),
    element = VALUES(element),
    damage = VALUES(damage),
    mp_cost = VALUES(mp_cost),
    cooldown = VALUES(cooldown),
    realm_required = VALUES(realm_required),
    passive_effect_json = VALUES(passive_effect_json),
    upgrade_cost_json = VALUES(upgrade_cost_json),
    enabled = VALUES(enabled),
    description = VALUES(description);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8047, 'CORE_PATTERN_REFLOW_KEEPER', '丹纹回息', 'EPIC', JSON_OBJECT('mp', 24, 'defense', 4), '掌握丹纹回息', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8147, 'CORE_PATTERN_REFLOW_LEARNED', '丹纹回息', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1, 'detail', JSON_OBJECT('skillCode', 'CORE_PATTERN_REFLOW')), JSON_OBJECT('exp', 390, 'spiritStone', 104, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_PATTERN_REFLOW_KEEPER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
