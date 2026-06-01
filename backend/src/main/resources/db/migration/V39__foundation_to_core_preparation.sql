INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6027, 'CORE_SEED_PILL', '凝丹引', 'PILL', 'EPIC', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 80), JSON_OBJECT('type', 'ADD_EXP', 'value', 140))), '灰烬熔窟、筑基金丹前炼丹', '以炉心灰晶、定息丹和遗迹剑片合炼的金丹前引，能把道基火息暂时压成丹胚。', 1)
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
    (12121, 'CORE_SEED_PILL_RECIPE', 'ALCHEMY', '炼制凝丹引', 5,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1), JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_SEED_PILL', 'quantity', 1)), 'professionExp', 72),
        JSON_ARRAY('金丹前准备', '筑基圆满', '秘境后段'),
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
    (8029, 'CORE_SEED_GUIDE', '凝丹引路', 'EPIC', JSON_OBJECT('mp', 18, 'attack', 2), '炼制凝丹引', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8129, 'CORE_SEED_CRAFT', '凝丹有引', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CORE_SEED_PILL_RECIPE')), JSON_OBJECT('exp', 280, 'spiritStone', 78, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1))), 'CORE_SEED_GUIDE', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
