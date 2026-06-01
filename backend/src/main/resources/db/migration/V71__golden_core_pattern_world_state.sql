INSERT INTO world_state_template (id, code, name, summary, modifier_json, weight, enabled)
VALUES
    (2109, 'CORE_PATTERN_TIDE', '丹纹回潮', '断碑遗迹的丹纹余痕随潮灵墨气回涌，金丹修士在照影台周边探索更易稳住回压。', JSON_OBJECT('cultivationRateMultiplier', 1.03, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.08, 'explorationRiskMultiplier', 0.90, 'rareDropChanceMultiplier', 1.12), 1, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    summary = VALUES(summary),
    modifier_json = VALUES(modifier_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);
