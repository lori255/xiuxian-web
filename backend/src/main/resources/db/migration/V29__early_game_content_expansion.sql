INSERT INTO skill (id, code, name, type, path_type, element, damage, mp_cost, cooldown, realm_required, passive_effect_json, upgrade_cost_json, enabled, description)
VALUES
    (1008, 'EARTH_GUARD', '厚土守势', 'DEFENSE', 'DEFENSE', 'EARTH', 0, 10, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 130, 'learnSpiritStone', 32, 'upgradeExpBase', 95, 'upgradeSpiritStoneBase', 24), 1, '以土行灵力稳住下盘，适合面对高爆发敌人时护住经脉。'),
    (1009, 'VINE_BINDING', '缠藤术', 'CONTROL', 'COMBAT', 'WOOD', 38, 14, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 170, 'learnSpiritStone', 42, 'upgradeExpBase', 112, 'upgradeSpiritStoneBase', 30), 1, '借草木灵机牵制敌身，伤害不高但施展稳定。'),
    (1010, 'WIND_CUT', '流风刃', 'ATTACK', 'COMBAT', 'WIND', 54, 20, 2, 'FOUNDATION', JSON_OBJECT(), JSON_OBJECT('learnExp', 300, 'learnSpiritStone', 76, 'upgradeExpBase', 150, 'upgradeSpiritStoneBase', 40), 1, '筑基后可凝风成刃，适合对付行动敏捷的敌人。'),
    (1013, 'MIND_STILL_MANTRA', '守心诀', 'PASSIVE', 'MIND', 'WATER', 0, 0, 0, 'QI_REFINING', JSON_OBJECT('mp', 8, 'defense', 1), JSON_OBJECT('learnExp', 220, 'learnSpiritStone', 55, 'upgradeExpBase', 135, 'upgradeSpiritStoneBase', 36), 1, '收束心神、压住杂念，适合探索高风险区域前装配。')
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

INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order)
VALUES
    (2006, 'QINGXI_FERRY', 1001, '清溪渡口', 'ZONE', 'MARKET', 'QI_REFINING', 1.28, 3, '坊市水路的低阶集散地，灵贝、药草和护送委托都从这里转运。', 45),
    (2007, 'BLACKSTONE_MINE', 1001, '黑石矿脉', 'ZONE', 'RESOURCE', 'QI_REFINING', 1.55, 5, '外门弟子能接触到的第一处矿脉，矿气厚重，也常有守矿妖物出没。', 55),
    (2008, 'FLAME_WASTE_EDGE', 1001, '炎荒外缘', 'ZONE', 'WILD', 'FOUNDATION', 1.78, 6, '落日山脉外围的灼热荒地，适合筑基修士寻找火骨与清剿线索。', 65)
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    name = VALUES(name),
    hierarchy_type = VALUES(hierarchy_type),
    region_type = VALUES(region_type),
    min_realm = VALUES(min_realm),
    cultivation_rate = VALUES(cultivation_rate),
    risk_level = VALUES(risk_level),
    description = VALUES(description),
    sort_order = VALUES(sort_order);

INSERT INTO world_state_template (id, code, name, summary, modifier_json, weight, enabled)
VALUES
    (2106, 'ALCHEMY_WARMTH', '丹炉余温', '宗门丹炉余温未散，采药与炼丹相关机缘更容易串联。', JSON_OBJECT('cultivationRateMultiplier', 1.02, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.08, 'explorationRiskMultiplier', 0.94, 'rareDropChanceMultiplier', 1.08), 2, 1),
    (2107, 'VEIN_RESONANCE', '地脉震鸣', '矿脉深处灵机震动，资源点与精英敌踪都比平日活跃。', JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.06, 'explorationRewardMultiplier', 1.06, 'explorationRiskMultiplier', 1.08, 'rareDropChanceMultiplier', 1.14), 2, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    summary = VALUES(summary),
    modifier_json = VALUES(modifier_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6011, 'SHADOW_RETREAT_TALISMAN', '遁影符', 'TALISMAN', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('battleSupply', 'RETREAT_GUARD'), '制符、副业、散修劫客', '斗法前携带的撤退符箓，战败时自动燃尽，降低撤退损失并保留后续线索。', 1),
    (6012, 'BLACK_IRON_ORE', '黑铁矿', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '黑石矿脉、矿卫掉落', '沉重的低阶灵矿，可用于炼器、宗门资源点和坊市求购。', 1),
    (6013, 'WATER_SPIRIT_SHELL', '水灵贝', 'MATERIAL', 'COMMON', 'QI_REFINING', JSON_OBJECT('effects', JSON_ARRAY()), '清溪渡口、水泽精怪', '含有温和水灵的贝壳，是炼丹调和和坊市短期需求材料。', 1),
    (6014, 'FIRE_BONE_CHIP', '炎骨片', 'MATERIAL', 'UNCOMMON', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '炎荒外缘、炎骨兽', '带有余温的兽骨碎片，可用于筑基后的护甲与火系补给。', 1),
    (6106, 'STREAM_CLOUD_BOOTS', '溪云履', 'EQUIPMENT', 'COMMON', 'QI_REFINING', JSON_OBJECT('slot', 'BOOTS', 'hp', 10, 'mp', 8), '清溪渡口、水泽精怪', '轻便的渡口法履，能稳住湿滑地面上的灵力步伐。', 1),
    (6107, 'BLACK_IRON_AXE', '黑铁矿斧', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'WEAPON', 'attack', 9, 'defense', 1), '黑石矿脉、矿卫掉落', '矿工法器改造而成，笨重但破甲稳定。', 1),
    (6108, 'FLAME_BONE_ARMOR', '炎骨甲', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'ARMOR', 'hp', 36, 'attack', 2, 'defense', 7), '炎荒外缘、炎骨兽', '以炎骨片和皮革缝成的护甲，筑基后能承受灼热灵压。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO npc_template (id, code, name, npc_type, realm, realm_level, max_hp, max_mp, attack, defense, skills_json, decision_tree_json, drop_table_json, profile_text, opening_line, defeat_line, victory_line, respawn_seconds)
VALUES
    (3006, 'REEF_SHELL_SPIRIT', '礁壳水魅', 'MONSTER', 'QI_REFINING', 3, 120, 55, 18, 8, JSON_ARRAY('VINE_BINDING', 'WATER_SHIELD'), JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_45', 'action', 'WATER_SHIELD'), JSON_OBJECT('when', 'default', 'action', 'VINE_BINDING'))), JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 10, 'max', 24), JSON_OBJECT('item', 'WATER_SPIRIT_SHELL', 'chance', 0.32), JSON_OBJECT('item', 'STREAM_CLOUD_BOOTS', 'chance', 0.10)), '清溪渡口附近的水泽精怪，常在船桩和礁石间偷吸灵贝精华。', '礁壳水魅攀上湿滑木桩，壳纹里泛起细碎水光。', '水魅缩回礁壳，几枚灵贝从缝隙里滚落。', '水魅卷起水线缠住脚踝，把你拖离渡口浅滩。', 360),
    (3007, 'BLACKSTONE_MINE_GUARD', '黑石矿卫', 'GUARDIAN', 'QI_REFINING', 6, 210, 80, 26, 18, JSON_ARRAY('EARTH_GUARD', 'BASIC_SWORD_QI'), JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_50', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'default', 'action', 'BASIC_SWORD_QI'))), JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 26, 'max', 52), JSON_OBJECT('item', 'BLACK_IRON_ORE', 'chance', 0.42), JSON_OBJECT('item', 'BLACK_IRON_AXE', 'chance', 0.13)), '矿脉旧阵凝成的粗重守卫，会把误入矿道的人当作盗采者。', '黑石矿卫拖着矿镐踏出阴影，土黄色阵纹沿着石甲亮起。', '矿卫石甲崩落，露出几块温热黑铁矿。', '矿卫一镐砸碎地面，震得你气血翻涌。', 900),
    (3008, 'FLAME_BONE_BEAST', '炎骨兽', 'ELITE', 'FOUNDATION', 2, 300, 110, 38, 20, JSON_ARRAY('FIRE_BURST', 'EARTH_GUARD', 'WIND_CUT'), JSON_OBJECT('rules', JSON_ARRAY(JSON_OBJECT('when', 'self_hp_lt_40', 'action', 'EARTH_GUARD'), JSON_OBJECT('when', 'enemy_has_shield', 'action', 'WIND_CUT'), JSON_OBJECT('when', 'default', 'action', 'FIRE_BURST'))), JSON_ARRAY(JSON_OBJECT('item', 'spirit_stone', 'min', 72, 'max', 130), JSON_OBJECT('item', 'FIRE_BONE_CHIP', 'chance', 0.36), JSON_OBJECT('item', 'FLAME_BONE_ARMOR', 'chance', 0.10)), '炎荒外缘的筑基凶兽，骨缝中残留火灵，适合作为宗门清剿目标。', '炎骨兽从热浪后方现身，骨刺上燃着暗红火星。', '炎骨兽倒伏在焦土上，骨缝火光逐渐熄灭。', '炎骨兽踏碎焦土，火浪逼得你连退数步。', 1500)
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
    (4007, 3006, 2006, 5, 360),
    (4008, 3007, 2007, 3, 900),
    (4009, 3008, 2008, 2, 1500)
ON DUPLICATE KEY UPDATE
    template_id = VALUES(template_id),
    region_id = VALUES(region_id),
    max_count = VALUES(max_count),
    respawn_seconds = VALUES(respawn_seconds);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, reward_json, enabled)
VALUES
    (5005, 'DAILY_EXPLORE_3', '完成三次探索行动', 'EXPLORE', 3, JSON_OBJECT('exp', 150, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CLEAR_TOXIN_PILL', 'quantity', 1))), 1),
    (5006, 'DAILY_PROFESSION_1', '完成一次副业炼制', 'PROFESSION_CRAFT', 1, JSON_OBJECT('exp', 100, 'spiritStone', 28, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

INSERT INTO exploration_event_template (id, code, region_id, name, event_type, description, choices_json, weight, enabled)
VALUES
    (7021, 'FERRY_SHELL_TIDE', 2006, '退潮灵贝', 'GATHER', '清溪退潮后，浅滩石缝里露出一串泛着水光的灵贝。', JSON_ARRAY(JSON_OBJECT('code', 'PRY_SHELLS', 'label', '撬取灵贝', 'risk', 10, 'reward', JSON_OBJECT('exp', 75, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2)))), JSON_OBJECT('code', 'MARK_TIDE', 'label', '记录潮位', 'risk', 2, 'reward', JSON_OBJECT('exp', 45, 'spiritStone', 16))), 12, 1),
    (7022, 'FERRY_PRICE_BOARD', 2006, '渡口价牌', 'MERCHANT', '坊市跑船人在木牌上改写收购价，水灵贝和凝露草都被标了红圈。', JSON_ARRAY(JSON_OBJECT('code', 'ASK_BUYER', 'label', '询问买家去向', 'risk', 0, 'reward', JSON_OBJECT('exp', 60, 'spiritStone', 18)), JSON_OBJECT('code', 'TRADE_SAMPLE', 'label', '换一枚通脉丸', 'costSpiritStone', 36, 'risk', 0, 'reward', JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1))))), 10, 1),
    (7023, 'FERRY_ESCORT_BOAT', 2006, '护送渡舟', 'RISK', '一艘载着药篓的小舟要穿过雾湾，船夫愿付灵石请修士护送。', JSON_ARRAY(JSON_OBJECT('code', 'ESCORT_BOAT', 'label', '护送渡舟', 'risk', 24, 'reward', JSON_OBJECT('exp', 120, 'spiritStone', 34, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1)))), JSON_OBJECT('code', 'CHECK_CARGO', 'label', '先验看药篓', 'risk', 8, 'reward', JSON_OBJECT('exp', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1))))), 8, 1),
    (7024, 'FERRY_REED_WHISPER', 2006, '芦苇低语', 'CHANCE', '渡口外的芦苇无风自摇，像有水泽精怪在低声模仿人语。', JSON_ARRAY(JSON_OBJECT('code', 'LISTEN_REEDS', 'label', '听辨低语', 'risk', 16, 'reward', JSON_OBJECT('exp', 105, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1)))), JSON_OBJECT('code', 'LIGHT_LANTERN', 'label', '点灯驱散水影', 'risk', 6, 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 20))), 6, 1),
    (7025, 'MINE_SURFACE_ORE', 2007, '露天黑矿', 'GATHER', '矿道外侧有几块新裂开的黑铁矿，矿气沉重但尚未深入地底。', JSON_ARRAY(JSON_OBJECT('code', 'CHISEL_ORE', 'label', '凿取矿石', 'risk', 18, 'reward', JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2)))), JSON_OBJECT('code', 'SORT_LOW_ORE', 'label', '筛出低品矿', 'risk', 6, 'reward', JSON_OBJECT('exp', 65, 'spiritStone', 26))), 12, 1),
    (7026, 'MINE_CRACKED_SUPPORT', 2007, '裂木支架', 'TRAP', '矿道支架被震裂，若不处理，后续采矿和宗门登记都会更危险。', JSON_ARRAY(JSON_OBJECT('code', 'REINFORCE_SUPPORT', 'label', '加固支架', 'risk', 22, 'reward', JSON_OBJECT('exp', 130, 'spiritStone', 30)), JSON_OBJECT('code', 'RETREAT_MAP', 'label', '后撤绘制险图', 'risk', 8, 'reward', JSON_OBJECT('exp', 80, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))))), 9, 1),
    (7027, 'MINE_GUARD_FOOTPRINT', 2007, '矿卫足印', 'RISK', '矿道湿土上有沉重脚印，边缘还残着土黄色阵光。', JSON_ARRAY(JSON_OBJECT('code', 'FOLLOW_STEPS', 'label', '追踪矿卫', 'risk', 30, 'reward', JSON_OBJECT('exp', 150, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_AXE', 'quantity', 1)))), JSON_OBJECT('code', 'REPORT_PATTERN', 'label', '记录阵光纹路', 'risk', 10, 'reward', JSON_OBJECT('exp', 90, 'spiritStone', 34))), 7, 1),
    (7028, 'MINE_SECT_MARKER', 2007, '旧宗门界桩', 'HIDDEN', '半截界桩埋在矿渣里，上面还能辨认出宗门早年的采矿印记。', JSON_ARRAY(JSON_OBJECT('code', 'RUB_MARKER', 'label', '拓印界桩', 'risk', 12, 'reward', JSON_OBJECT('exp', 115, 'spiritStone', 42)), JSON_OBJECT('code', 'DIG_MARKER_BASE', 'label', '挖开界桩底座', 'risk', 26, 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 3))))), 5, 1),
    (7029, 'WASTE_FIRE_BONE', 2008, '焦土火骨', 'GATHER', '焦土里露出数枚温热骨片，火灵已经散去大半。', JSON_ARRAY(JSON_OBJECT('code', 'COLLECT_BONES', 'label', '收取火骨', 'risk', 24, 'reward', JSON_OBJECT('exp', 160, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1)))), JSON_OBJECT('code', 'COOL_WITH_QI', 'label', '以灵力降温', 'risk', 14, 'reward', JSON_OBJECT('exp', 130, 'spiritStone', 36))), 10, 1),
    (7030, 'WASTE_HEAT_MIRAGE', 2008, '热浪幻影', 'TRAP', '热浪中浮出一座虚假的石门，稍不留神就会被引向裂谷。', JSON_ARRAY(JSON_OBJECT('code', 'ANCHOR_MIND', 'label', '守心穿过幻影', 'risk', 32, 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1)))), JSON_OBJECT('code', 'CIRCLE_AROUND', 'label', '绕开热浪', 'risk', 12, 'reward', JSON_OBJECT('exp', 115))), 8, 1),
    (7031, 'WASTE_BEAST_LAIR', 2008, '炎骨兽巢', 'RISK', '焦石背后有新鲜爪痕，巢穴边缘堆着被烧裂的兽骨。', JSON_ARRAY(JSON_OBJECT('code', 'BAIT_BEAST', 'label', '诱出炎骨兽', 'risk', 40, 'reward', JSON_OBJECT('exp', 230, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1)))), JSON_OBJECT('code', 'TAKE_BONE_SAMPLE', 'label', '只取骨片样本', 'risk', 18, 'reward', JSON_OBJECT('exp', 155, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1))))), 5, 1),
    (7032, 'WASTE_PATROL_CAMP', 2008, '废弃巡营', 'CHANCE', '旧巡营的旗杆倒在沙里，残旗上还缝着宗门清剿标记。', JSON_ARRAY(JSON_OBJECT('code', 'READ_PATROL_LOG', 'label', '翻看巡营旧录', 'risk', 16, 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 48)), JSON_OBJECT('code', 'SALVAGE_SUPPLY', 'label', '整理残余补给', 'risk', 20, 'reward', JSON_OBJECT('exp', 135, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1))))), 7, 1)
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
    (8012, 'FERRY_TIDE_LISTENER', '渡口听潮', 'UNCOMMON', JSON_OBJECT('mp', 8, 'defense', 1), '在清溪渡口完成三次探索', 1),
    (8013, 'MINE_MARKER_KEEPER', '矿脉备案人', 'RARE', JSON_OBJECT('defense', 3, 'hp', 8), '发现并登记矿脉线索', 1),
    (8014, 'FLAME_WASTE_TRIALIST', '荒骨试胆', 'RARE', JSON_OBJECT('attack', 2, 'hp', 14), '在炎荒外缘取得火骨样本', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8112, 'QINGXI_FERRY_PROGRESS', '潮声入账', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('regionId', '2006', 'success', 'true')), JSON_OBJECT('exp', 120, 'spiritStone', 30, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))), 'FERRY_TIDE_LISTENER', 1),
    (8113, 'BLACKSTONE_MINE_CLUE', '矿脉归档', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('rewardItem', 'BLACK_IRON_ORE', 'success', 'true')), JSON_OBJECT('exp', 140, 'spiritStone', 35), 'MINE_MARKER_KEEPER', 1),
    (8114, 'FLAME_BONE_SAMPLE', '荒骨入囊', 'EXPLORE', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('rewardItem', 'FIRE_BONE_CHIP', 'success', 'true')), JSON_OBJECT('exp', 170, 'spiritStone', 42), 'FLAME_WASTE_TRIALIST', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9004, 'SECT_FERRY_LEDGER', '整理渡口行情', 'SUPPORT', JSON_OBJECT(), JSON_OBJECT('exp', 95, 'spiritStone', 18, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))), 24, 1),
    (9005, 'SECT_MINE_SAMPLE', '上交矿脉样本', 'DONATE', JSON_OBJECT('spiritStone', 20), JSON_OBJECT('exp', 110, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 38, 1),
    (9006, 'SECT_WASTE_PATROL', '炎荒外围巡查', 'PATROL', JSON_OBJECT(), JSON_OBJECT('exp', 150, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SHADOW_RETREAT_TALISMAN', 'quantity', 1))), 42, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);

INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9105, 1, 6011, 90, 2, 1),
    (9106, 1, 6106, 95, 1, 1),
    (9107, 2, 6107, 160, 1, 1)
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);

INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10004, 'FERRY_LEDGER_45M', '渡口账册', 'FIELD', 45, JSON_OBJECT(), JSON_OBJECT('exp', 70, 'spiritStone', 22, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 1))), 'FIELD', 1),
    (10005, 'MINE_SURVEY_90M', '矿脉勘测', 'ARTIFACT', 90, JSON_OBJECT('spiritStone', 18), JSON_OBJECT('exp', 130, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2))), 'ARTIFACT', 1),
    (10006, 'WASTE_PATROL_120M', '炎荒巡守', 'CULTIVATION', 120, JSON_OBJECT('spiritStone', 35), JSON_OBJECT('exp', 190, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1))), 'CULTIVATION', 1)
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
    (11104, 'SPIRIT_FIELD', 'FERRY_LEDGER_45M', 2, 1),
    (11105, 'FORGING_BENCH', 'MINE_SURVEY_90M', 2, 1),
    (11106, 'CAVE_DWELLING', 'WASTE_PATROL_120M', 3, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);

INSERT INTO recipe_template (id, code, profession_code, name, min_level, input_json, output_json, usage_tags_json, success_rate_json, enabled)
VALUES
    (12105, 'WATER_SHELL_MERIDIAN_RECIPE', 'ALCHEMY', '调制水贝通脉丸', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2), JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1)), 'professionExp', 22),
        JSON_ARRAY('突破准备', '水系调和', '坊市流通'),
        JSON_OBJECT('base', 100),
        1),
    (12106, 'BLACK_IRON_AXE_RECIPE', 'ARTIFACT', '锻造黑铁矿斧', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 3), JSON_OBJECT('code', 'WOLF_FANG', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_AXE', 'quantity', 1)), 'professionExp', 24),
        JSON_ARRAY('炼器', '矿脉材料', '战斗装备'),
        JSON_OBJECT('base', 100),
        1),
    (12107, 'FLAME_BONE_ARMOR_RECIPE', 'ARTIFACT', '缝炼炎骨甲', 1,
        JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 2), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)),
        JSON_OBJECT('items', JSON_ARRAY(JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1)), 'professionExp', 32),
        JSON_ARRAY('筑基护甲', '火系材料', '高风险探索'),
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

INSERT INTO map_node (id, code, region_id, anchor_tile_id, name, node_type, parent_code, continent_name, zone_name, danger_level, spirit_density, resource_tags_json, encounter_tags_json, unlock_rule_json, description, sort_order, enabled)
VALUES
    (15007, 'QINGXI_FERRY_NODE', 2006, NULL, '清溪渡口', 'MARKET', '', '东荒', '清溪水路', 3, 62, JSON_ARRAY('水灵贝', '水系材料', '行商线索'), JSON_ARRAY('水泽精怪'), JSON_OBJECT('default', true), '青云坊通往水泽的渡口，行情、护送和水系材料会在这里汇合。', 45, 1),
    (15008, 'BLACKSTONE_MINE_NODE', 2007, NULL, '黑石矿脉', 'MINE', '', '东荒', '落日山脉', 5, 74, JSON_ARRAY('黑铁矿', '炼器材料'), JSON_ARRAY('矿脉守卫'), JSON_OBJECT('default', true), '低阶炼器材料的主要产地，矿卫、塌方和宗门资源点围绕此处展开。', 55, 1),
    (15009, 'FLAME_WASTE_EDGE_NODE', 2008, NULL, '炎荒外缘', 'WASTELAND', '', '东荒', '落日山脉', 6, 66, JSON_ARRAY('炎骨片', '火系材料'), JSON_ARRAY('荒原凶兽', '精英敌人'), JSON_OBJECT('minRealm', 'FOUNDATION'), '筑基修士开始接触的灼热荒地，火骨、清剿和高风险探索在这里递进。', 65, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    region_id = VALUES(region_id),
    node_type = VALUES(node_type),
    continent_name = VALUES(continent_name),
    zone_name = VALUES(zone_name),
    danger_level = VALUES(danger_level),
    spirit_density = VALUES(spirit_density),
    resource_tags_json = VALUES(resource_tags_json),
    encounter_tags_json = VALUES(encounter_tags_json),
    unlock_rule_json = VALUES(unlock_rule_json),
    description = VALUES(description),
    sort_order = VALUES(sort_order),
    enabled = VALUES(enabled);

INSERT INTO map_route (id, from_node_id, to_node_id, route_type, travel_seconds, spirit_stone_cost, min_realm, unlock_rule_json, enabled)
VALUES
    (15113, 15001, 15007, 'FLYING', 20, 1, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15114, 15007, 15001, 'FLYING', 20, 1, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15115, 15007, 15003, 'FLYING', 25, 2, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15116, 15003, 15007, 'FLYING', 25, 2, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15117, 15007, 15008, 'FLYING', 40, 3, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15118, 15008, 15007, 'FLYING', 40, 3, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15119, 15008, 15005, 'FLYING', 35, 4, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15120, 15005, 15008, 'FLYING', 35, 4, 'QI_REFINING', JSON_OBJECT('default', true), 1),
    (15121, 15005, 15009, 'FLYING', 55, 8, 'FOUNDATION', JSON_OBJECT('minRealm', 'FOUNDATION'), 1),
    (15122, 15009, 15005, 'FLYING', 55, 8, 'FOUNDATION', JSON_OBJECT('minRealm', 'FOUNDATION'), 1),
    (15123, 15008, 15009, 'FLYING', 60, 9, 'FOUNDATION', JSON_OBJECT('minRealm', 'FOUNDATION'), 1),
    (15124, 15009, 15008, 'FLYING', 60, 9, 'FOUNDATION', JSON_OBJECT('minRealm', 'FOUNDATION'), 1)
ON DUPLICATE KEY UPDATE
    route_type = VALUES(route_type),
    travel_seconds = VALUES(travel_seconds),
    spirit_stone_cost = VALUES(spirit_stone_cost),
    min_realm = VALUES(min_realm),
    unlock_rule_json = VALUES(unlock_rule_json),
    enabled = VALUES(enabled);
