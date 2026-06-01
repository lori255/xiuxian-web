INSERT INTO event_chain_template (id, code, name, region_tag, terrain_tag, route_tags_json, min_realm, max_steps, trigger_json, linked_systems_json, enabled)
VALUES
    (9100, 'ASH_VAULT_CLUE', '灰烬熔窟线索', 'SECRET_REALM', 'wasteland', JSON_ARRAY('筑基', '秘境', '灰骨'), 'FOUNDATION', 3, JSON_OBJECT('specialLocation', 'SECRET_REALM', 'resourceTag', '火系材料'), JSON_ARRAY('exploration', 'secretRealm', 'crafting'), 1)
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
    (9219, 'ASH_VAULT_CLUE', 1, '灰纹入口', '炎荒地的秘境裂口边缘有灰纹浮动，像是通向更深的熔窟。', JSON_ARRAY(
        JSON_OBJECT('code', 'READ_ASH_GRAIN', 'label', '辨认灰纹走向', 'risk', 10, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'COLLECT_WARM_DUST', 'label', '收取温热灰粉', 'risk', 16, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 85, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))))
    ), JSON_OBJECT('clue', '灰纹指向炎荒秘境深处', 'linked', JSON_ARRAY('secretRealm', 'crafting'))),
    (9220, 'ASH_VAULT_CLUE', 2, '残炉听息', '裂口下方传来缓慢炉息，焦骨板在热流里发出细响。', JSON_ARRAY(
        JSON_OBJECT('code', 'STABILIZE_BREATH', 'label', '稳住炉息节奏', 'risk', 18, 'effect', 'CLUE', 'reward', JSON_OBJECT('exp', 100, 'spiritStone', 24)),
        JSON_OBJECT('code', 'PRY_BONE_PLATE', 'label', '撬取焦骨板', 'risk', 28, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))))
    ), JSON_OBJECT('clue', '残炉仍能开启一段熔窟通路', 'linked', JSON_ARRAY('secretRealm'))),
    (9221, 'ASH_VAULT_CLUE', 3, '熔窟开隙', '灰纹和炉息终于对齐，秘境裂口短暂稳定，可以进入灰烬熔窟。', JSON_ARRAY(
        JSON_OBJECT('code', 'ENTER_ASH_VAULT', 'label', '前往秘境页', 'risk', 0, 'effect', 'SECRET_REALM', 'routeTarget', '/secret-realm', 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 30)),
        JSON_OBJECT('code', 'MARK_VAULT_ROUTE', 'label', '标记熔窟路线', 'risk', 4, 'effect', 'CLUE', 'routeTarget', '/world', 'reward', JSON_OBJECT('exp', 90, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1))))
    ), JSON_OBJECT('clue', '灰烬熔窟入口已稳定', 'linked', JSON_ARRAY('secretRealm', 'world')))
ON DUPLICATE KEY UPDATE
    chain_code = VALUES(chain_code),
    step_index = VALUES(step_index),
    title = VALUES(title),
    content = VALUES(content),
    choices_json = VALUES(choices_json),
    outcome_json = VALUES(outcome_json);
