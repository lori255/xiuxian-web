INSERT INTO world_state_template (id, code, name, summary, modifier_json, weight, enabled)
VALUES
    (2108, 'CORE_LIGHT_RIPPLE', '丹光回澜', '断碑遗迹深处丹光回澜，金丹照影台周边线索更容易显露。', JSON_OBJECT('cultivationRateMultiplier', 1.04, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.10, 'explorationRiskMultiplier', 0.92, 'rareDropChanceMultiplier', 1.18), 1, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    summary = VALUES(summary),
    modifier_json = VALUES(modifier_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);
