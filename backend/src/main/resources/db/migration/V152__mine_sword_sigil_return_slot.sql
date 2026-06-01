INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (
        7054,
        'MINE_SWORD_SIGIL_RETURN_SLOT',
        2007,
        '矿槽回印旧路',
        'GATHER',
        '佩印复校后的剑印靠近旧矿槽时微微发热，槽底黑铁矿气与遗迹剑片残注重新浮出，可以复测温锋剑留下的回印痕路。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CHECK_RETURN_SLOT', 'label', '核对回印旧槽', 'risk', 16, 'reward', JSON_OBJECT('exp', 125, 'spiritStone', 24, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
            JSON_OBJECT('code', 'SETTLE_SIGIL_TRACE', 'label', '沉定剑印回痕', 'risk', 30, 'reward', JSON_OBJECT('exp', 165, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
        ),
        6,
        1
    )
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (
        6120,
        'MINE_SWORD_SIGIL_ANCHOR',
        '回印定槽钉',
        'EQUIPMENT',
        'RARE',
        'FOUNDATION',
        JSON_OBJECT('slot', 'TALISMAN', 'attack', 2, 'defense', 3, 'mp', 16),
        '矿槽回印复测、回印定槽',
        '把回印复测后的旧槽气机压成一枚小钉，可让筑基修士在矿槽旧路中更稳地承接温锋剑余意。',
        1
    )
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
    (
        12128,
        'MINE_SWORD_SIGIL_ANCHOR_RECIPE',
        'ARTIFACT',
        '锻造回印定槽钉',
        4,
        JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_DOSSIER_SIGIL', 'quantity', 1), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_SIGIL_ANCHOR', 'quantity', 1)), 'professionExp', 66),
        JSON_ARRAY('筑基符器', '矿槽回印', '旧路定槽'),
        JSON_OBJECT('base', 100),
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_level = VALUES(min_level),
    input_json = VALUES(input_json),
    output_json = VALUES(output_json),
    usage_tags_json = VALUES(usage_tags_json),
    success_rate_json = VALUES(success_rate_json),
    enabled = VALUES(enabled);

INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (
        9021,
        'SECT_MINE_SWORD_SIGIL_FIELD_NOTE',
        '登记矿槽回印样本',
        'SUPPORT',
        JSON_OBJECT('spiritStone', 26),
        JSON_OBJECT('exp', 200, 'spiritStone', 40, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
        62,
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);

INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (
        10026,
        'MINE_SWORD_SIGIL_ANCHOR_240M',
        '回印定槽',
        'TALISMAN',
        240,
        JSON_OBJECT('spiritStone', 62),
        JSON_OBJECT('exp', 260, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MINE_SWORD_SIGIL_ANCHOR', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'TALISMAN',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    duration_minutes = VALUES(duration_minutes),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    slot_type = VALUES(slot_type),
    enabled = VALUES(enabled);

INSERT INTO facility_task (id, facility_code, long_task_template_code, required_level, enabled)
VALUES
    (11126, 'FORGING_BENCH', 'MINE_SWORD_SIGIL_ANCHOR_240M', 4, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (
        5046,
        'DAILY_MINE_SWORD_SIGIL_RETURN_SLOT',
        '完成一次矿槽回印复测',
        'EXPLORE',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('event', 'MINE_SWORD_SIGIL_RETURN_SLOT', 'choice', 'SETTLE_SIGIL_TRACE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')),
        JSON_OBJECT('exp', 160, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
        1
    ),
    (
        5047,
        'DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE',
        '完成一次回印样本登记',
        'SECT_CONTRIBUTION',
        62,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_SIGIL_FIELD_NOTE')),
        JSON_OBJECT('exp', 180, 'spiritStone', 48, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
        1
    ),
    (
        5048,
        'DAILY_MINE_SWORD_SIGIL_ANCHOR',
        '完成一次回印定槽',
        'LONG_TASK',
        1,
        'FOUNDATION',
        JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_SIGIL_ANCHOR_240M')),
        JSON_OBJECT('exp', 195, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        1
    )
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
    (8090, 'MINE_SWORD_SIGIL_RETURN_TRACER', '回印探槽', 'RARE', JSON_OBJECT('attack', 1, 'defense', 1, 'mp', 7), '佩印复校后回到黑石矿脉，完成矿槽回印复测并带回可登记的旧槽样本', 1),
    (8091, 'SECT_MINE_SWORD_SIGIL_FIELD_CLERK', '回印录手', 'RARE', JSON_OBJECT('defense', 1, 'mp', 8), '把矿槽回印样本登记进宗门矿槽卷宗，供后续弟子按样复测旧路', 1),
    (8092, 'MINE_SWORD_SIGIL_ANCHOR_KEEPER', '回印定槽', 'RARE', JSON_OBJECT('attack', 1, 'defense', 2, 'mp', 9), '完成回印定槽长期派遣，把剑印旧路压成可佩戴的定槽钉', 1),
    (8093, 'MINE_SWORD_SIGIL_ANCHOR_WEARER', '定槽佩钉', 'RARE', JSON_OBJECT('defense', 2, 'mp', 8), '首次佩戴回印定槽钉，让矿槽旧路中的温锋剑余意稳定回流', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (
        8190,
        'MINE_SWORD_SIGIL_RETURN_SLOT_SETTLED',
        '回印探槽',
        'EXPLORE',
        JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('event', 'MINE_SWORD_SIGIL_RETURN_SLOT', 'choice', 'SETTLE_SIGIL_TRACE', 'rewardItem', 'BRINE_SPIRIT_INK', 'success', 'true')),
        JSON_OBJECT('exp', 220, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))),
        'MINE_SWORD_SIGIL_RETURN_TRACER',
        1
    ),
    (
        8191,
        'SECT_MINE_SWORD_SIGIL_FIELD_NOTE_DONE',
        '回印录样',
        'SECT_CONTRIBUTION',
        JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 62, 'detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_SIGIL_FIELD_NOTE')),
        JSON_OBJECT('exp', 225, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))),
        'SECT_MINE_SWORD_SIGIL_FIELD_CLERK',
        1
    ),
    (
        8192,
        'MINE_SWORD_SIGIL_ANCHOR_DONE',
        '回印定槽',
        'LONG_TASK',
        JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_SIGIL_ANCHOR_240M')),
        JSON_OBJECT('exp', 245, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))),
        'MINE_SWORD_SIGIL_ANCHOR_KEEPER',
        1
    ),
    (
        8193,
        'MINE_SWORD_SIGIL_ANCHOR_EQUIPPED',
        '定槽佩钉',
        'EQUIP_ITEM',
        JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1, 'detail', JSON_OBJECT('itemCode', 'MINE_SWORD_SIGIL_ANCHOR')),
        JSON_OBJECT('exp', 205, 'spiritStone', 52),
        'MINE_SWORD_SIGIL_ANCHOR_WEARER',
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
