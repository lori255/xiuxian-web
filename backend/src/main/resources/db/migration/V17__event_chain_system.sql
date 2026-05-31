CREATE TABLE IF NOT EXISTS event_chain_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    region_tag VARCHAR(64) NOT NULL DEFAULT '',
    terrain_tag VARCHAR(32) NOT NULL DEFAULT '',
    route_tags_json JSON NOT NULL,
    min_realm VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING',
    max_steps INT NOT NULL DEFAULT 1,
    trigger_json JSON NOT NULL,
    linked_systems_json JSON NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_event_chain_trigger (terrain_tag, enabled),
    INDEX idx_event_chain_realm (min_realm, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS event_step_template (
    id BIGINT PRIMARY KEY,
    chain_code VARCHAR(64) NOT NULL,
    step_index INT NOT NULL,
    title VARCHAR(96) NOT NULL,
    content VARCHAR(512) NOT NULL,
    choices_json JSON NOT NULL,
    outcome_json JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_event_step (chain_code, step_index),
    CONSTRAINT fk_event_step_chain FOREIGN KEY (chain_code) REFERENCES event_chain_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS player_event_chain (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    tile_id BIGINT NULL,
    chain_code VARCHAR(64) NOT NULL,
    current_step INT NOT NULL DEFAULT 1,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    state_json JSON NOT NULL,
    discovered_clues_json JSON NOT NULL,
    expires_at DATETIME NOT NULL,
    completed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_player_event_chain_active (player_id, status, expires_at),
    INDEX idx_player_event_chain_tile (tile_id, status),
    CONSTRAINT fk_player_event_chain_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_event_chain_chain FOREIGN KEY (chain_code) REFERENCES event_chain_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO event_chain_template (id, code, name, region_tag, terrain_tag, route_tags_json, min_realm, max_steps, trigger_json, linked_systems_json, enabled)
VALUES
    (9101, 'HERB_FIELD_CLUE', '灵草圃线索', 'RESOURCE', 'forest', JSON_ARRAY('丹修', '采集'), 'QI_REFINING', 3, JSON_OBJECT('specialLocation', 'HERB_FIELD', 'resourceTag', '灵草'), JSON_ARRAY('exploration', 'crafting', 'market'), 1),
    (9102, 'RUINS_SWORD_ECHO_CHAIN', '遗迹剑鸣', 'RUINS', 'ruins', JSON_ARRAY('剑修', '战斗'), 'QI_REFINING', 3, JSON_OBJECT('specialLocation', 'RUINS', 'encounterTag', '遗迹残影'), JSON_ARRAY('exploration', 'battle', 'chronicle'), 1)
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
    (9201, 'HERB_FIELD_CLUE', 1, '辨认草脉', '灵草圃边缘有新鲜折痕，像是有人刚采走一批嫩芽。', JSON_ARRAY(
        JSON_OBJECT('code', 'TRACE_SCENT', 'label', '循着草木清气追踪', 'risk', 8, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'MARK_FIELD', 'label', '标记可采集位置', 'risk', 3, 'effect', 'RESOURCE')
    ), JSON_OBJECT('clue', '草木清气指向更深处', 'linked', JSON_ARRAY('crafting', 'market'))),
    (9202, 'HERB_FIELD_CLUE', 2, '采集分流', '你找到了灵草生长更旺的支脉，可选择稳妥采集或记录行情。', JSON_ARRAY(
        JSON_OBJECT('code', 'GATHER_BATCH', 'label', '采一批可用灵草', 'risk', 12, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 40, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)))),
        JSON_OBJECT('code', 'PRICE_NOTE', 'label', '记录坊市行情线索', 'risk', 0, 'effect', 'CLUE', 'reward', JSON_OBJECT('spiritStone', 12))
    ), JSON_OBJECT('clue', '灵草行情线索已记录', 'linked', JSON_ARRAY('market'))),
    (9205, 'HERB_FIELD_CLUE', 3, '归档草价', '你将灵草产地、品质和坊市需求整理成一份可流通的行情札记。', JSON_ARRAY(
        JSON_OBJECT('code', 'MARKET_NOTE', 'label', '带着行情札记回坊市', 'risk', 0, 'effect', 'MARKET', 'routeTarget', '/market', 'reward', JSON_OBJECT('spiritStone', 18)),
        JSON_OBJECT('code', 'CRAFTING_SAMPLE', 'label', '留样供炼丹试验', 'risk', 6, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 60, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))
    ), JSON_OBJECT('clue', '灵草产地和行情已归档', 'linked', JSON_ARRAY('crafting', 'market'))),
    (9203, 'RUINS_SWORD_ECHO_CHAIN', 1, '回廊剑音', '断壁间传来细碎剑鸣，越靠近越能感到锋锐残意。', JSON_ARRAY(
        JSON_OBJECT('code', 'LISTEN_EDGE', 'label', '辨认剑鸣节奏', 'risk', 10, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'DRAW_WEAPON', 'label', '拔剑试探残影', 'risk', 18, 'effect', 'BATTLE')
    ), JSON_OBJECT('clue', '剑鸣来自坍塌殿廊之后', 'linked', JSON_ARRAY('battle', 'chronicle'))),
    (9204, 'RUINS_SWORD_ECHO_CHAIN', 2, '残影露锋', '一缕剑影贴着断碑浮现，像是在等待真正的对手。', JSON_ARRAY(
        JSON_OBJECT('code', 'CHALLENGE_SHADE', 'label', '挑战遗迹剑影', 'risk', 28, 'effect', 'CLUE'),
        JSON_OBJECT('code', 'RUBBING_MARK', 'label', '拓印剑痕后撤', 'risk', 8, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '遗迹剑痕已拓印', 'linked', JSON_ARRAY('battle', 'chronicle'))),
    (9206, 'RUINS_SWORD_ECHO_CHAIN', 3, '剑影邀战', '拓印完成后，断碑后的残影彻底凝实，向你递出最后一剑。', JSON_ARRAY(
        JSON_OBJECT('code', 'BATTLE_READY', 'label', '进入斗法准备', 'risk', 28, 'effect', 'BATTLE', 'routeTarget', '/battle?npc=3005&sourceType=EVENT_CHAIN&sourceName=遗迹剑鸣'),
        JSON_OBJECT('code', 'KEEP_FRAGMENT', 'label', '收好剑痕残片离开', 'risk', 5, 'effect', 'REWARD', 'reward', JSON_OBJECT('exp', 90, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('clue', '遗迹残影已显形', 'linked', JSON_ARRAY('battle', 'chronicle')))
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    content = VALUES(content),
    choices_json = VALUES(choices_json),
    outcome_json = VALUES(outcome_json);
