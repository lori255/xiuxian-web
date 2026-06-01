INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6115, 'CORE_LIGHT_SWORD', '丹光小剑', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'WEAPON', 'attack', 20, 'mp', 18), '金丹照影台、炼器台锻造', '以丹光碎片贴合残碑剑意重炼的小剑，适合金丹初期把外放灵压收束成稳定剑芒。', 1)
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
    (12123, 'CORE_LIGHT_SWORD_RECIPE', 'ARTIFACT', '锻造丹光小剑', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_SWORD', 'quantity', 1)), 'professionExp', 90),
        JSON_ARRAY('金丹初期', '遗迹剑意', '丹光炼器'),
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
    (8033, 'CORE_LIGHT_SMITH', '丹光铸锋', 'EPIC', JSON_OBJECT('attack', 4, 'mp', 14), '锻造丹光小剑', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8133, 'CORE_LIGHT_SWORD_CRAFT', '丹光铸锋', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CORE_LIGHT_SWORD_RECIPE')), JSON_OBJECT('exp', 410, 'spiritStone', 112, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_SMITH', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
