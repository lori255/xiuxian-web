INSERT INTO skill (id, code, name, type, path_type, element, damage, mp_cost, cooldown, realm_required, passive_effect_json, upgrade_cost_json, enabled, description)
VALUES
    (1016, 'EMBER_BLADE', '烬火刃', 'ATTACK', 'COMBAT', 'FIRE', 78, 30, 3, 'FOUNDATION', JSON_OBJECT(), JSON_OBJECT('learnExp', 420, 'learnSpiritStone', 105, 'upgradeExpBase', 175, 'upgradeSpiritStoneBase', 50), 1, '将炎荒余烬压入短刃，适合筑基初期处理火骨妖物。'),
    (1017, 'ASH_BODY_GUARD', '灰骨护身', 'DEFENSE', 'BODY', 'EARTH', 0, 24, 3, 'FOUNDATION', JSON_OBJECT('hp', 14, 'defense', 2), JSON_OBJECT('learnExp', 460, 'learnSpiritStone', 118, 'upgradeExpBase', 185, 'upgradeSpiritStoneBase', 54), 1, '以骨灰和土行灵力护住经脉，能缓冲炎荒热砂与兽骨冲撞。')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    path_type = VALUES(path_type),
    element = VALUES(element),
    damage = VALUES(damage),
    mp_cost = VALUES(mp_cost),
    cooldown = VALUES(cooldown),
    realm_required = VALUES(realm_required),
    passive_effect_json = VALUES(passive_effect_json),
    upgrade_cost_json = VALUES(upgrade_cost_json),
    enabled = VALUES(enabled),
    description = VALUES(description);

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds)
VALUES
    (3011, 'ASH_BONE_HUNTER', '灰骨猎修', 'ELITE', 'FOUNDATION', 2, 335, 130, 42, 21, JSON_ARRAY('EMBER_BLADE', 'WIND_CUT'), JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'enemy_has_shield', 'action', 'WIND_CUT'), JSON_OBJECT('when', 'default', 'action', 'EMBER_BLADE'))), JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 85, 'max', 150), JSON_OBJECT('item', 'ASH_BONE_DUST', 'chance', 0.34), JSON_OBJECT('item', 'FIRE_BONE_CHIP', 'chance', 0.28), JSON_OBJECT('item', 'EMBER_EDGE_RING', 'chance', 0.08)), '常在炎荒外缘捡拾兽骨的散修，懂得用灰烬遮蔽身形后突袭过路修士。', '灰骨猎修从热砂后抬起头，刀背上挂着半截焦骨。', '猎修的灰袍被火刃割裂，怀中骨灰散了一地。', '猎修一刀压住你的护体灵光，热砂顺势灌入伤口。', 1320),
    (3012, 'SCORCHED_BONE_SENTINEL', '焦骨巡卫', 'GUARDIAN', 'FOUNDATION', 3, 390, 120, 40, 27, JSON_ARRAY('ASH_BODY_GUARD', 'FIRE_BURST'), JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'ASH_BODY_GUARD'), JSON_OBJECT('when', 'default', 'action', 'FIRE_BURST'))), JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 95, 'max', 165), JSON_OBJECT('item', 'SCORCHED_BONE_PLATE', 'chance', 0.26), JSON_OBJECT('item', 'FIRE_CALM_POWDER', 'chance', 0.18), JSON_OBJECT('item', 'CHARRED_BONE_ARMGUARD', 'chance', 0.10)), '旧日巡营阵旗吸附火骨后形成的巡卫，会沿着残旗标记守住炎荒边界。', '焦骨巡卫从断旗阴影里站起，胸口骨板亮出暗红阵纹。', '巡卫胸前骨板裂开，残旗火星随风熄灭。', '焦骨巡卫举臂挡下攻势，反震的热浪逼得你后退。', 1560)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    npc_type = VALUES(npc_type),
    realm = VALUES(realm),
    realm_level = VALUES(realm_level),
    max_hp = VALUES(max_hp),
    max_mp = VALUES(max_mp),
    attack = VALUES(attack),
    defense = VALUES(defense),
    skills_json = VALUES(skills_json),
    decision_tree_json = VALUES(decision_tree_json),
    drop_table_json = VALUES(drop_table_json),
    profile_text = VALUES(profile_text),
    opening_line = VALUES(opening_line),
    defeat_line = VALUES(defeat_line),
    victory_line = VALUES(victory_line),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO npc_spawn (id, template_id, region_id, max_count, respawn_seconds)
VALUES
    (4012, 3011, 2008, 2, 1320),
    (4013, 3012, 2008, 1, 1560)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id),
    region_id = VALUES(region_id),
    max_count = VALUES(max_count),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6022, 'ASH_BONE_DUST', '灰骨粉', 'MATERIAL', 'UNCOMMON', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '炎荒外缘、灰骨猎修', '炎骨被热砂磨成的细粉，可入丹也可调和护身灰纹。', 1),
    (6023, 'SCORCHED_BONE_PLATE', '焦骨板', 'MATERIAL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '炎荒外缘、焦骨巡卫', '巡营阵旗烧结出的骨板，仍残留稳定火行阵纹。', 1),
    (6024, 'ASH_GUARD_POWDER', '灰骨护脉散', 'PILL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'HEAL_HP', 'value', 70), JSON_OBJECT('type', 'RESTORE_MP', 'value', 45))), '炎荒炼丹、宗门清剿补给', '以灰骨粉和伏火散调成的粉散，能在炎荒热浪中稳住气血。', 1),
    (6111, 'EMBER_EDGE_RING', '烬刃戒', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'attack', 3, 'mp', 14), '炎荒外缘、灰骨猎修、制符配方', '以咸灵墨封住余烬刃意的小戒，适合筑基初期火行攻势。', 1),
    (6112, 'CHARRED_BONE_ARMGUARD', '焦骨臂甲', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'ARMOR', 'hp', 30, 'defense', 5, 'attack', 1), '炎荒外缘、焦骨巡卫、炼器配方', '焦骨板和炎骨甲片重新缝锻的臂甲，能承受短促热浪冲击。', 1)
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
    (12116, 'ASH_GUARD_POWDER_RECIPE', 'ALCHEMY', '炼制灰骨护脉散', 3,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1), JSON_OBJECT('code', 'FIRE_CALM_POWDER', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1)), 'professionExp', 38),
        JSON_ARRAY('炎荒补给', '筑基调息', '清剿准备'),
        JSON_OBJECT('base', 100),
        1),
    (12117, 'EMBER_EDGE_RING_RECIPE', 'TALISMAN', '炼封烬刃戒', 3,
        JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'EMBER_EDGE_RING', 'quantity', 1)), 'professionExp', 42),
        JSON_ARRAY('火行攻势', '筑基护符', '炎荒掉落'),
        JSON_OBJECT('base', 100),
        1),
    (12118, 'CHARRED_BONE_ARMGUARD_RECIPE', 'ARTIFACT', '锻造焦骨臂甲', 3,
        JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1), JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 2)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'CHARRED_BONE_ARMGUARD', 'quantity', 1)), 'professionExp', 48),
        JSON_ARRAY('筑基护具', '炎荒材料', '清剿装备'),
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
    (7039, 'WASTE_EMBER_RIDGE', 2008, '余烬山脊', 'RISK', '山脊被炎火反复舔过，石缝里还残留着半干的灰烬和骨片。', JSON_ARRAY(
        JSON_OBJECT('code', 'CLIMB_RIDGE', 'label', '攀上山脊', 'risk', 22, 'reward', JSON_OBJECT('exp', 140, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1)))),
        JSON_OBJECT('code', 'FOLLOW_WIND', 'label', '顺风绕行', 'risk', 8, 'reward', JSON_OBJECT('exp', 80, 'spiritStone', 24))
    ), 11, 1),
    (7040, 'WASTE_BONE_CACHE', 2008, '焦骨藏匣', 'GATHER', '半埋在热砂里的旧匣被烧得发黑，匣口仍压着残余禁制。', JSON_ARRAY(
        JSON_OBJECT('code', 'OPEN_CACHE', 'label', '破开旧匣', 'risk', 30, 'reward', JSON_OBJECT('exp', 175, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1)))),
        JSON_OBJECT('code', 'TAKE_ONLY_DUST', 'label', '只取灰骨粉', 'risk', 12, 'reward', JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))))
    ), 9, 1),
    (7041, 'WASTE_RESCUE_TORCH', 2008, '焦火求援', 'MERCHANT', '一支残破巡营火把还在冒烟，附近似乎有被困的外门弟子。', JSON_ARRAY(
        JSON_OBJECT('code', 'SAVE_TRAINEE', 'label', '营救外门弟子', 'risk', 18, 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1)))),
        JSON_OBJECT('code', 'ASK_ROUTE', 'label', '询问炎荒路线', 'risk', 4, 'reward', JSON_OBJECT('exp', 85, 'spiritStone', 18))
    ), 10, 1),
    (7042, 'WASTE_SENTINEL_SHADOW', 2008, '巡卫残影', 'CHANCE', '热风里时常浮出一队旧巡卫残影，像是在守着早就烧毁的边界。', JSON_ARRAY(
        JSON_OBJECT('code', 'FOLLOW_SHADOW', 'label', '顺着残影前进', 'risk', 34, 'reward', JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CHARRED_BONE_ARMGUARD', 'quantity', 1)))),
        JSON_OBJECT('code', 'OBSERVE_PATROL', 'label', '记录巡卫步点', 'risk', 10, 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 28))
    ), 8, 1)
ON DUPLICATE KEY UPDATE
    region_id = VALUES(region_id),
    name = VALUES(name),
    event_type = VALUES(event_type),
    description = VALUES(description),
    choices_json = VALUES(choices_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8024, 'ASH_WASTE_SCOUT', '灰荒探路人', 'RARE', JSON_OBJECT('hp', 12, 'defense', 2), '完成炎荒灰骨相关探索', 1),
    (8025, 'EMBER_EDGE_DISCIPLE', '烬刃初成', 'RARE', JSON_OBJECT('attack', 3, 'mp', 8), '学会筑基火行过渡技能', 1),
    (8026, 'CHARRED_BONE_WARDEN', '焦骨守卫者', 'EPIC', JSON_OBJECT('hp', 18, 'defense', 3), '击破炎荒焦骨巡卫或完成焦骨臂甲炼制', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8124, 'ASH_WASTE_ROUTE', '灰荒路线', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 2, 'detail', JSON_OBJECT('regionId', '2008', 'success', 'true')), JSON_OBJECT('exp', 190, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))), 'ASH_WASTE_SCOUT', 1),
    (8125, 'EMBER_BLADE_MASTERED', '烬刃初试', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1, 'detail', JSON_OBJECT('skillCode', 'EMBER_BLADE')), JSON_OBJECT('exp', 130, 'spiritStone', 28), 'EMBER_EDGE_DISCIPLE', 1),
    (8126, 'CHARRED_BONE_CRAFT', '焦骨成甲', 'PROFESSION', JSON_OBJECT('actionType', 'PROFESSION_CRAFT', 'targetCount', 1, 'detail', JSON_OBJECT('recipeCode', 'CHARRED_BONE_ARMGUARD_RECIPE')), JSON_OBJECT('exp', 210, 'spiritStone', 52, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))), 'CHARRED_BONE_WARDEN', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9011, 'SECT_ASH_DUST', '呈交灰骨粉', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 140, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))), 36, 1),
    (9012, 'SECT_SCORCHED_PLATE', '上缴焦骨板', 'DONATE', JSON_OBJECT('spiritStone', 24), JSON_OBJECT('exp', 180, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))), 50, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9114, 2, 6022, 112, 2, 1),
    (9115, 3, 6023, 198, 1, 1),
    (9116, 3, 6024, 165, 1, 1),
    (9117, 3, 6111, 210, 1, 1),
    (9118, 3, 6112, 225, 1, 1)
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);

INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10011, 'ASH_BONE_SORT_120M', '灰骨筛拣', 'FIELD', 120, JSON_OBJECT('spiritStone', 26), JSON_OBJECT('exp', 165, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1))), 'FIELD', 1),
    (10012, 'SCORCHED_PLATE_QUENCH_150M', '焦骨淬板', 'ARTIFACT', 150, JSON_OBJECT('spiritStone', 42), JSON_OBJECT('exp', 210, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1))), 'ARTIFACT', 1)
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
    (11111, 'SPIRIT_FIELD', 'ASH_BONE_SORT_120M', 3, 1),
    (11112, 'FORGING_BENCH', 'SCORCHED_PLATE_QUENCH_150M', 3, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);
