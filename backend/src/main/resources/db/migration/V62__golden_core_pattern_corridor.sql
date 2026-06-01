INSERT INTO event_chain_template (id, code, name, region_tag, terrain_tag, route_tags_json, min_realm, max_steps, trigger_json, linked_systems_json, enabled)
VALUES
    (9108, 'CORE_PATTERN_CORRIDOR', '丹纹回廊', 'RUINS', 'ruins', JSON_ARRAY('金丹', '丹纹', '护符'), 'GOLDEN_CORE', 3, JSON_OBJECT('specialLocation', 'RUINS', 'resourceTag', '丹纹余痕'), JSON_ARRAY('exploration', 'crafting', 'longTask', 'battle'), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_tag = VALUES(region_tag),
    terrain_tag = VALUES(terrain_tag),
    route_tags_json = VALUES(route_tags_json),
    min_realm = VALUES(min_realm),
    max_steps = VALUES(max_steps),
    trigger_json = VALUES(trigger_json),
    linked_systems_json = VALUES(linked_systems_json),
    enabled = VALUES(enabled);

INSERT INTO event_step_template (id, chain_code, step_index, title, content, choices_json, outcome_json)
VALUES
    (9225, 'CORE_PATTERN_CORRIDOR', 1, '余纹回响', '守影定纹后的护符在照影台外侧轻轻发热，断碑裂缝里残留的丹纹开始彼此应和。', JSON_ARRAY(
        JSON_OBJECT('code', 'ALIGN_TALISMAN_PATTERN', 'label', '以护符对齐余纹', 'risk', 14, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 32)),
        JSON_OBJECT('code', 'COLLECT_PATTERN_INK', 'label', '收取纹路墨息', 'risk', 24, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 165, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
    ), JSON_OBJECT('clue', '护符能压住回廊外侧的丹纹回潮', 'linked', JSON_ARRAY('crafting', 'longTask'))),
    (9226, 'CORE_PATTERN_CORRIDOR', 2, '护纹石龛', '回廊石龛里嵌着一枚暗淡金点，只有把护符纹路压稳后，丹光碎片才不会被震散。', JSON_ARRAY(
        JSON_OBJECT('code', 'STEADY_WARD_SIGIL', 'label', '稳住护纹石龛', 'risk', 20, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 175, 'spiritStone', 38)),
        JSON_OBJECT('code', 'PRY_CORE_LIGHT_DUST', 'label', '撬取丹光残片', 'risk', 36, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 215, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '石龛后的丹纹指向更深处的守影残台', 'linked', JSON_ARRAY('battle', 'crafting'))),
    (9227, 'CORE_PATTERN_CORRIDOR', 3, '残台定影', '回廊尽头的残台还留着丹纹守影散去后的淡影，可以选择继续温养护符，或把路线标记给后续派遣。', JSON_ARRAY(
        JSON_OBJECT('code', 'MARK_WARDING_ROUTE', 'label', '标记定纹派遣路线', 'risk', 4, 'effect', 'CLUE', 'routeTarget', '/long-tasks', 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
        JSON_OBJECT('code', 'TEMPER_PATTERN_TALISMAN', 'label', '温养丹纹护符', 'risk', 18, 'effect', 'REWARD', 'routeTarget', '/professions', 'reward', JSON_OBJECT('exp', 230, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_PATTERN_TALISMAN', 'quantity', 1))))
    ), JSON_OBJECT('clue', '丹纹回廊已被重新标记，可反复支撑护符与派遣路线', 'linked', JSON_ARRAY('longTask', 'crafting')))
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    content = VALUES(content),
    choices_json = VALUES(choices_json),
    outcome_json = VALUES(outcome_json);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8042, 'CORE_PATTERN_CORRIDOR_KEEPER', '回廊定纹', 'EPIC', JSON_OBJECT('defense', 4, 'mp', 18, 'attack', 1), '完成丹纹回廊事件链', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8142, 'CORE_PATTERN_CORRIDOR_CHAIN', '回廊定纹', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('chainCode', 'CORE_PATTERN_CORRIDOR')), JSON_OBJECT('exp', 410, 'spiritStone', 116, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_CORRIDOR_KEEPER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5013, 'DAILY_CORE_PATTERN_CORRIDOR', '追踪一次丹纹回廊', 'EXPLORE', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('chainCode', 'CORE_PATTERN_CORRIDOR')), JSON_OBJECT('exp', 250, 'spiritStone', 66, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

UPDATE map_node
SET resource_tags_json = JSON_ARRAY('丹光碎片', '金丹材料', '遗迹剑意', '丹纹余痕'),
    encounter_tags_json = JSON_ARRAY('丹光照影', '金影试压', '丹纹守影')
WHERE code = 'CORE_LIGHT_DAIS_NODE';
