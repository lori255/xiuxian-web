INSERT INTO skill (id, code, name, type, path_type, element, damage, mp_cost, cooldown, realm_required, passive_effect_json, upgrade_cost_json, enabled, description)
VALUES
    (1018, 'CORE_PATTERN_GUARD', '丹纹护身', 'DEFENSE', 'DEFENSE', 'METAL', 0, 38, 4, 'GOLDEN_CORE', JSON_OBJECT('mp', 6, 'defense', 2), JSON_OBJECT('learnExp', 760, 'learnSpiritStone', 190, 'upgradeExpBase', 270, 'upgradeSpiritStoneBase', 76), 1, '以照影丹纹护住金丹回潮，适合在金丹期斗法中抵住高压爆发。')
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
    (8039, 'CORE_PATTERN_GUARDIAN', '丹纹护身', 'EPIC', JSON_OBJECT('mp', 16, 'defense', 4), '掌握丹纹护身', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8139, 'CORE_PATTERN_GUARD_LEARNED', '丹纹护身', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1, 'detail', JSON_OBJECT('skillCode', 'CORE_PATTERN_GUARD')), JSON_OBJECT('exp', 360, 'spiritStone', 96, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_GUARDIAN', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
