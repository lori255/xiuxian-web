INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6011, 'SHADOW_RETREAT_TALISMAN', '遁影符', 'TALISMAN', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('battleSupply', 'RETREAT_GUARD'), '制符、副业、散修劫客', '斗法前携带的撤退符箓，战败时自动燃尽，降低撤退损失并保留后续线索。', 1)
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
    (12104, 'SHADOW_RETREAT_TALISMAN_RECIPE', 'TALISMAN', '绘制遁影符', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1)), 'professionExp', 18),
        JSON_ARRAY('战斗补给', '撤退保护', '一次性符箓'),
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
