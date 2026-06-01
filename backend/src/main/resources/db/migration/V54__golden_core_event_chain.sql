INSERT INTO event_chain_template (id, code, name, region_tag, terrain_tag, route_tags_json, min_realm, max_steps, trigger_json, linked_systems_json, enabled)
VALUES
    (9107, 'CORE_LIGHT_CLUE', '丹光照影线索', 'RUINS', 'ruins', JSON_ARRAY('金丹', '丹光', '秘境'), 'GOLDEN_CORE', 3, JSON_OBJECT('specialLocation', 'RUINS', 'resourceTag', '丹光碎片'), JSON_ARRAY('exploration', 'secretRealm', 'crafting', 'cave'), 1)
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
    (9222, 'CORE_LIGHT_CLUE', 1, '丹纹初照', '照影台外侧的断碑浮出一圈金色丹纹，纹路随呼吸明暗起伏。', JSON_ARRAY(
        JSON_OBJECT('code', 'READ_CORE_PATTERN', 'label', '辨认丹纹起伏', 'risk', 12, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'COLLECT_LIGHT_DUST', 'label', '收拢细碎金尘', 'risk', 22, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1))))
    ), JSON_OBJECT('clue', '丹纹指向照影台内侧的试压石阶', 'linked', JSON_ARRAY('secretRealm', 'crafting'))),
    (9223, 'CORE_LIGHT_CLUE', 2, '试压石阶', '石阶上的金影压痕会随着金丹灵压变化，稍有急躁就会反震经脉。', JSON_ARRAY(
        JSON_OBJECT('code', 'STEADY_CORE_LIGHT', 'label', '稳住金丹灵压', 'risk', 18, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 34)),
        JSON_OBJECT('code', 'PRY_LIGHT_FRAGMENT', 'label', '撬取丹光碎片', 'risk', 34, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '试压石阶能稳定照影台入口', 'linked', JSON_ARRAY('secretRealm', 'cave'))),
    (9224, 'CORE_LIGHT_CLUE', 3, '照影台门', '丹纹和石阶压痕逐渐对齐，照影台内侧短暂敞开一线金光。', JSON_ARRAY(
        JSON_OBJECT('code', 'ENTER_CORE_LIGHT_DAIS', 'label', '前往秘境页', 'risk', 0, 'effect', 'SECRET_REALM', 'routeTarget', '/secret-realm', 'reward', JSON_OBJECT('exp', 180, 'spiritStone', 42)),
        JSON_OBJECT('code', 'MARK_TEMPER_ROUTE', 'label', '标记温养路线', 'risk', 6, 'effect', 'CLUE', 'routeTarget', '/cave', 'reward', JSON_OBJECT('exp', 150, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '金丹照影台入口已可短暂稳定', 'linked', JSON_ARRAY('secretRealm', 'cave')))
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    content = VALUES(content),
    choices_json = VALUES(choices_json),
    outcome_json = VALUES(outcome_json);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8036, 'CORE_LIGHT_CLUE_KEEPER', '丹纹引路', 'EPIC', JSON_OBJECT('mp', 18, 'attack', 2, 'defense', 2), '完成丹光照影线索事件链', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8136, 'CORE_LIGHT_CLUE_CHAIN', '丹纹引路', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('chainCode', 'CORE_LIGHT_CLUE')), JSON_OBJECT('exp', 380, 'spiritStone', 102, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_CLUE_KEEPER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
