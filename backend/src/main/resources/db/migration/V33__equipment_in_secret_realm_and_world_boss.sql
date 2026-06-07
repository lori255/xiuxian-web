-- V33 将装备计入秘境与世界 Boss 产出：
--   1) 新增元婴秘境「虚渊星墟」，步骤与首通奖励产出元婴装备/材料（既有金丹/筑基秘境已含装备，元婴此前为空白）。
--   2) 给现役世界 Boss 的高贡献档位补上装备掉落（重创/斩魔档各产出一件装备）。
-- 全部为新增/幂等更新，不破坏既有秘境与 Boss 数据。

-- 1) 元婴秘境（secret_realm_template，ID 9308，接续既有 9301-9307）
INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_tile_rule_json, entry_cost_json, step_count, drop_table_json, first_clear_reward_json, enabled)
VALUES
    (9308, 'VOID_STAR_RUIN', '虚渊星墟', 'NASCHANT_SOUL', JSON_OBJECT('specialLocation', 'RUINS', 'terrain', 'ruins'), JSON_OBJECT('spiritStone', 120), 4, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'EVENT', 'title', '叩问星门', 'reward', JSON_OBJECT('exp', 320, 'spiritStone', 60)),
        JSON_OBJECT('step', 2, 'type', 'GATHER', 'title', '采撷魂晶', 'reward', JSON_OBJECT('exp', 360, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VOID_SOUL_CRYSTAL', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '虚影试魂', 'npcTemplateId', 3023, 'reward', JSON_OBJECT('exp', 420, 'items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_SOUL_CHARM', 'quantity', 1)))),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '星墟魂主', 'npcTemplateId', 3026, 'reward', JSON_OBJECT('exp', 520, 'items', JSON_ARRAY(JSON_OBJECT('code', 'VOID_SOUL_CRYSTAL', 'quantity', 2), JSON_OBJECT('code', 'NASCENT_REVIVE_PILL', 'quantity', 1))))
    ), JSON_OBJECT('exp', 760, 'items', JSON_ARRAY(JSON_OBJECT('code', 'NASCENT_STARTREAD_BOOTS', 'quantity', 1), JSON_OBJECT('code', 'VOID_SOUL_CRYSTAL', 'quantity', 2))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_realm = VALUES(min_realm),
    entrance_tile_rule_json = VALUES(entrance_tile_rule_json),
    entry_cost_json = VALUES(entry_cost_json),
    step_count = VALUES(step_count),
    drop_table_json = VALUES(drop_table_json),
    first_clear_reward_json = VALUES(first_clear_reward_json),
    enabled = VALUES(enabled);

-- 2) 现役世界 Boss（12001）高贡献档位补装备掉落（重创=黑铁矿斧，斩魔=炎骨甲）。
--    说明：世界 Boss 刷新固定取 id 最小的启用模板，故直接增益现役 Boss 奖励，保证可被领取。
UPDATE world_boss_template
SET contribution_reward_json = JSON_ARRAY(
        JSON_OBJECT('code', 'PARTICIPATE', 'label', '参与', 'minDamage', 1, 'reward', JSON_OBJECT('exp', 80, 'spiritStone', 20, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SPIRIT_HERB', 'quantity', 1)))),
        JSON_OBJECT('code', 'ASSIST', 'label', '协战', 'minPercent', 0.5, 'reward', JSON_OBJECT('exp', 160, 'spiritStone', 42, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1)))),
        JSON_OBJECT('code', 'MAIN_FORCE', 'label', '主力', 'minPercent', 2, 'reward', JSON_OBJECT('exp', 310, 'spiritStone', 88, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1)))),
        JSON_OBJECT('code', 'HEAVY_HIT', 'label', '重创', 'minPercent', 5, 'reward', JSON_OBJECT('exp', 620, 'spiritStone', 180, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1), JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 3), JSON_OBJECT('code', 'BLACK_IRON_AXE', 'quantity', 1)))),
        JSON_OBJECT('code', 'VANQUISH', 'label', '斩魔', 'minPercent', 10, 'reward', JSON_OBJECT('exp', 980, 'spiritStone', 320, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2), JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 2), JSON_OBJECT('code', 'FLAME_BONE_ARMOR', 'quantity', 1))))
    )
WHERE id = 12001;
