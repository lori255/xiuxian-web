INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6029, 'CORE_PRESSURE_PILL', '丹压丸', 'PILL', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 95), JSON_OBJECT('type', 'ADD_EXP', 'value', 180))), '金丹照影台、炼丹调压', '以丹光碎片和熔窟定息丹合炼的小丸，适合金丹初成后收束外泄灵压。', 1)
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
    (12122, 'CORE_PRESSURE_PILL_RECIPE', 'ALCHEMY', '炼制丹压丸', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PRESSURE_PILL', 'quantity', 1)), 'professionExp', 82),
        JSON_ARRAY('金丹初期', '秘境后调息', '灵压稳定'),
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
    (8031, 'CORE_PRESSURE_STEADY', '丹压初稳', 'EPIC', JSON_OBJECT('mp', 22, 'defense', 2), '炼制丹压丸', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8131, 'CORE_PRESSURE_PILL_CRAFT', '丹压初稳', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CORE_PRESSURE_PILL_RECIPE')), JSON_OBJECT('exp', 360, 'spiritStone', 96, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PRESSURE_STEADY', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
