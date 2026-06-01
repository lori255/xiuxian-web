INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6118, 'MINE_SWORD_BLANK_EDGE', '矿槽温锋剑', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'WEAPON', 'attack', 16, 'mp', 10, 'defense', 1), '黑石矿脉、剑坯温养、炼器台锻造', '以矿槽剑坯的锋意碎片、黑铁矿和铁脉心锻成的过渡剑器，能在筑基中段提前适应遗迹剑意。', 1)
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
    (12126, 'MINE_SWORD_BLANK_EDGE_RECIPE', 'ARTIFACT', '锻造矿槽温锋剑', 3,
        JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2), JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_BLANK_EDGE', 'quantity', 1)), 'professionExp', 52),
        JSON_ARRAY('筑基剑器', '矿槽锋意', '丹光小剑前置'),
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
    (5037, 'DAILY_MINE_SWORD_BLANK_EDGE', '完成一次矿槽温锋剑锻造', 'PROFESSION_CRAFT', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('recipeCode', 'MINE_SWORD_BLANK_EDGE_RECIPE')), JSON_OBJECT('exp', 175, 'spiritStone', 46, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1)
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
    (8077, 'MINE_SWORD_BLANK_EDGE_SMITH', '矿槽温锋', 'RARE', JSON_OBJECT('attack', 3, 'mp', 6), '亲手锻造矿槽温锋剑', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8177, 'MINE_SWORD_BLANK_EDGE_CRAFTED', '矿槽温锋', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'MINE_SWORD_BLANK_EDGE_RECIPE')), JSON_OBJECT('exp', 235, 'spiritStone', 62, 'items', JSON_ARRAY(JSON_OBJECT('code', 'IRON_VEIN_CORE', 'quantity', 1))), 'MINE_SWORD_BLANK_EDGE_SMITH', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
