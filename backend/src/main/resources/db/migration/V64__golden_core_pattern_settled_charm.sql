INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6117, 'CORE_PATTERN_SETTLED_CHARM', '丹纹定佩', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'TALISMAN', 'mp', 30, 'defense', 5, 'attack', 2), '丹纹回廊、制符台重调', '以丹纹护符为底，重新压入回廊调纹后的丹光与潮灵墨，能让金丹初期修士更稳地承受灵压回潮。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO recipe_template (id, code, profession_code, name, min_level, input_json, output_json, usage_tags_json, success_rate_json, enabled)
VALUES
    (12125, 'CORE_PATTERN_SETTLED_CHARM_RECIPE', 'TALISMAN', '重调丹纹定佩', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_SETTLED_CHARM', 'quantity', 1)), 'professionExp', 94),
        JSON_ARRAY('金丹初期', '丹纹回廊', '制符护身'),
        JSON_OBJECT('base', 100),
        1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    profession_code = VALUES(profession_code),
    min_level = VALUES(min_level),
    input_json = VALUES(input_json),
    output_json = VALUES(output_json),
    usage_tags_json = VALUES(usage_tags_json),
    success_rate_json = VALUES(success_rate_json),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8044, 'CORE_PATTERN_SETTLER', '丹纹定佩', 'EPIC', JSON_OBJECT('defense', 4, 'mp', 22, 'attack', 2), '重调丹纹定佩', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8144, 'CORE_PATTERN_SETTLED_CHARM_CRAFT', '丹纹定佩', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CORE_PATTERN_SETTLED_CHARM_RECIPE')), JSON_OBJECT('exp', 430, 'spiritStone', 118, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 'CORE_PATTERN_SETTLER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
