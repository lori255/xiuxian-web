INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6025, 'ASH_HEART_CINDER', '炉心灰晶', 'MATERIAL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '灰烬熔窟炉心、洞府温炉', '灰烬熔窟深处凝出的暗红灰晶，可温养道基火息，也能作为符器炉心。', 1),
    (6026, 'VAULT_STILLNESS_PILL', '熔窟定息丹', 'PILL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 58), JSON_OBJECT('type', 'ADD_EXP', 'value', 95))), '灰烬熔窟炼丹、洞府调息', '以炉心灰晶压住火息后炼成的定息丹，适合筑基中后段秘境后调息。', 1),
    (6113, 'ASH_RESONANCE_BELL', '灰响铃', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'mp', 20, 'defense', 2, 'attack', 2), '灰烬熔窟、炼器台温炉', '以炉心灰晶和焦骨板炼成的小铃，轻响时能稳住火息与护体灵纹。', 1)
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
    (12119, 'VAULT_STILLNESS_PILL_RECIPE', 'ALCHEMY', '炼制熔窟定息丹', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1), JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'VAULT_STILLNESS_PILL', 'quantity', 1)), 'professionExp', 54),
        JSON_ARRAY('秘境后调息', '筑基进阶', '火息稳定'),
        JSON_OBJECT('base', 100),
        1),
    (12120, 'ASH_RESONANCE_BELL_RECIPE', 'ARTIFACT', '锻造灰响铃', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1), JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_RESONANCE_BELL', 'quantity', 1)), 'professionExp', 60),
        JSON_ARRAY('秘境符器', '火息护持', '筑基法器'),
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

UPDATE secret_realm_template
SET drop_table_json = JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '拾灰辨脉', 'reward', JSON_OBJECT('exp', 95, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1)))),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '避开熔岩余脉', 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 24)),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '灰火巡脉', 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1)))),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '熔窟炉心', 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1), JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))))
    ),
    first_clear_reward_json = JSON_OBJECT('exp', 280, 'items', JSON_ARRAY(JSON_OBJECT('code', 'EMBER_EDGE_RING', 'quantity', 1), JSON_OBJECT('code', 'CHARRED_BONE_ARMGUARD', 'quantity', 1), JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1)))
WHERE code = 'ASH_REFINING_VAULT';

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8028, 'ASH_HEARTH_KEEPER', '守炉定息', 'EPIC', JSON_OBJECT('mp', 16, 'defense', 3), '炼制熔窟定息丹', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8128, 'ASH_HEARTH_CRAFT', '守炉成器', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'VAULT_STILLNESS_PILL_RECIPE')), JSON_OBJECT('exp', 240, 'spiritStone', 64, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))), 'ASH_HEARTH_KEEPER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10013, 'ASH_HEARTH_STILLNESS_180M', '熔窟定息', 'CULTIVATION', 180, JSON_OBJECT('spiritStone', 58), JSON_OBJECT('exp', 260, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))), 'CULTIVATION', 1),
    (10014, 'ASH_BELL_TUNING_180M', '灰响调炉', 'ARTIFACT', 180, JSON_OBJECT('spiritStone', 64), JSON_OBJECT('exp', 250, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_HEART_CINDER', 'quantity', 1))), 'ARTIFACT', 1)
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
    (11113, 'CAVE_DWELLING', 'ASH_HEARTH_STILLNESS_180M', 4, 1),
    (11114, 'FORGING_BENCH', 'ASH_BELL_TUNING_180M', 4, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);
