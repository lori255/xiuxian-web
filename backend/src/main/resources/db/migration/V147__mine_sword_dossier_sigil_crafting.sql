INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6119, 'MINE_SWORD_DOSSIER_SIGIL', '试剑校样剑印', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'attack', 2, 'defense', 2, 'mp', 14), '试剑卷宗校样、炼器台锻造', '把校样后的黑铁矿账和剑片残注封成的小印，可在筑基中段稳住矿槽温锋剑留下的细碎剑意。', 1)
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
    (12127, 'MINE_SWORD_DOSSIER_SIGIL_RECIPE', 'ARTIFACT', '锻造试剑校样剑印', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_DOSSIER_SIGIL', 'quantity', 1)), 'professionExp', 60),
        JSON_ARRAY('筑基符器', '试剑卷宗', '材料校样'),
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

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5044, 'DAILY_MINE_SWORD_DOSSIER_SIGIL', '完成一次试剑校样剑印锻造', 'PROFESSION_CRAFT', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'MINE_SWORD_DOSSIER_SIGIL_RECIPE')), JSON_OBJECT('exp', 185, 'spiritStone', 50, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8087, 'MINE_SWORD_DOSSIER_SIGIL_SMITH', '校样印手', 'RARE', JSON_OBJECT('attack', 1, 'defense', 1, 'mp', 8), '亲手把校样后的试剑卷宗封成筑基剑印', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8187, 'MINE_SWORD_DOSSIER_SIGIL_CRAFTED', '校样成印', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'MINE_SWORD_DOSSIER_SIGIL_RECIPE')), JSON_OBJECT('exp', 230, 'spiritStone', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_DOSSIER_SIGIL_SMITH', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
