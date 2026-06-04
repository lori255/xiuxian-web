INSERT INTO recipe_template (id, code, profession_code, name, min_level, input_json, output_json, usage_tags_json, success_rate_json, enabled)
VALUES
    (12129, 'SPIRIT_SEAL_TALISMAN_RECIPE', 'TALISMAN', '绘制镇灵符', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2), JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'VEIN_STABILIZING_PILL', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_SEAL_TALISMAN', 'quantity', 1)), 'professionExp', 76),
        JSON_ARRAY('灵根重塑', '稳定符箓', '宗门委托'),
        JSON_OBJECT('base', 100),
        1),
    (12130, 'MERIDIAN_GUARD_PILL_RECIPE', 'ALCHEMY', '炼制护脉丹', 4,
        JSON_ARRAY(JSON_OBJECT('code', 'VEIN_STABILIZING_PILL', 'quantity', 1), JSON_OBJECT('code', 'WARM_JADE_DEW', 'quantity', 2), JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MERIDIAN_GUARD_PILL', 'quantity', 1)), 'professionExp', 78),
        JSON_ARRAY('灵根重塑', '经脉护持', '炼丹稳定'),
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

INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (7055, 'MINE_JADE_MARROW_SEAM', 2007, '无垢玉髓矿缝', 'GATHER', '黑石矿脉深处裂开一线温润白光，玉髓被地气裹住，取出时需要稳住矿压。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CUT_JADE_MARROW', 'label', '剥取玉髓', 'risk', 34, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'PURE_JADE_MARROW', 'quantity', 1)))),
            JSON_OBJECT('code', 'MARK_MARROW_SEAM', 'label', '标记矿缝', 'risk', 12, 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 42))
        ), 4, 1),
    (7056, 'WASTE_LIGHTNING_SCAR', 2008, '雷痕焦脊', 'RISK', '炎荒外缘有一道新裂开的焦脊，残雷在骨灰下游走，偶尔凝出髓光。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'DRAW_LIGHTNING_MARROW', 'label', '牵出雷劫髓', 'risk', 46, 'reward', JSON_OBJECT('exp', 280, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LIGHTNING_MARROW', 'quantity', 1)))),
            JSON_OBJECT('code', 'GROUND_THUNDER_TRACE', 'label', '导散残雷', 'risk', 24, 'reward', JSON_OBJECT('exp', 180, 'spiritStone', 58))
        ), 3, 1),
    (7057, 'FERRY_ICE_CORE_COLD_POOL', 2006, '寒潭冰核', 'GATHER', '清溪支流尽头有一汪寒潭，潭底蓝白灵核随水脉缓慢转动。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'DIVE_FOR_ICE_CORE', 'label', '潜取玄冰灵核', 'risk', 42, 'reward', JSON_OBJECT('exp', 250, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MYSTIC_ICE_CORE', 'quantity', 1)))),
            JSON_OBJECT('code', 'SAMPLE_COLD_WATER', 'label', '采集寒潭水样', 'risk', 16, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))))
        ), 3, 1),
    (7058, 'RUINS_CREATION_DEW_POOL', 2005, '造化灵液浅池', 'HIDDEN', '断碑背面的浅池偶尔浮出青金色灵液，像是丹光与草木生机在此交汇。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'SKIM_CREATION_DEW', 'label', '撇取造化灵液', 'risk', 38, 'reward', JSON_OBJECT('exp', 260, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CREATION_SPIRIT_DEW', 'quantity', 1)))),
            JSON_OBJECT('code', 'SETTLE_DEW_RIPPLE', 'label', '沉降灵液波纹', 'risk', 18, 'reward', JSON_OBJECT('exp', 180, 'spiritStone', 60))
        ), 3, 1),
    (7059, 'RUINS_FIVE_ELEMENT_ORIGIN', 2005, '五行本源裂隙', 'RISK', '遗迹深层五色裂隙短暂张开，金木水火土的本源灵机在裂隙边缘凝成小块晶砂。',
        JSON_ARRAY(
            JSON_OBJECT('code', 'CONDENSE_ORIGIN', 'label', '凝取五行本源', 'risk', 48, 'reward', JSON_OBJECT('exp', 320, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIVE_ELEMENT_ORIGIN', 'quantity', 1)))),
            JSON_OBJECT('code', 'READ_ORIGIN_FLOW', 'label', '辨认本源流向', 'risk', 22, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
        ), 2, 1)
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9122, 3, 6031, 360, 1, 1),
    (9123, 3, 6032, 280, 1, 1),
    (9124, 3, 6034, 320, 1, 1),
    (9125, 4, 6036, 520, 1, 1),
    (9126, 4, 6038, 680, 1, 1)
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);

UPDATE secret_realm_template
SET first_clear_reward_json = JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'STREAM_CLOUD_BOOTS', 'quantity', 1), JSON_OBJECT('code', 'MYSTIC_ICE_CORE', 'quantity', 1)))
WHERE code = 'QINGXI_WATER_REALM';

UPDATE secret_realm_template
SET drop_table_json = JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'TRAP', 'title', '踏入热砂', 'reward', JSON_OBJECT('exp', 70, 'spiritStone', 18)),
        JSON_OBJECT('step', 2, 'type', 'GATHER', 'title', '拾取温骨', 'reward', JSON_OBJECT('exp', 82, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '骨火回潮', 'reward', JSON_OBJECT('exp', 96, 'spiritStone', 26)),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '炎骨兽影', 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 2), JSON_OBJECT('code', 'LIGHTNING_MARROW', 'quantity', 1))))
    ),
    first_clear_reward_json = JSON_OBJECT('exp', 220, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1), JSON_OBJECT('code', 'PURE_JADE_MARROW', 'quantity', 1)))
WHERE code = 'FLAME_BONE_CRYPT';

UPDATE secret_realm_template
SET drop_table_json = JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'EVENT', 'title', '照见丹影', 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 28)),
        JSON_OBJECT('step', 2, 'type', 'GATHER', 'title', '收拢丹光', 'reward', JSON_OBJECT('exp', 170, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'CREATION_SPIRIT_DEW', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '金影试压', 'reward', JSON_OBJECT('exp', 210, 'spiritStone', 42)),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '台心照神', 'reward', JSON_OBJECT('exp', 260, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'FIVE_ELEMENT_ORIGIN', 'quantity', 1))))
    ),
    first_clear_reward_json = JSON_OBJECT('exp', 360, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_CHARM', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'HEAVEN_MARROW_CRYSTAL', 'quantity', 1), JSON_OBJECT('code', 'CHAOS_SOURCE_CORE', 'quantity', 1)))
WHERE code = 'CORE_LIGHT_DAIS';
