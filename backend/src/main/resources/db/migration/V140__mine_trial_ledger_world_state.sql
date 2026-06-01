INSERT INTO world_state_template (id, code, name, summary, modifier_json, weight, enabled)
VALUES
    (
        2110,
        'MINE_TRIAL_LEDGER_WIND',
        '试剑账风',
        '矿槽试剑卷宗在坊市和宗门间流转，黑铁矿、遗迹剑片等筑基材料的去向更容易摸清。',
        JSON_OBJECT('cultivationRateMultiplier', 1.00, 'battleRewardMultiplier', 1.00, 'explorationRewardMultiplier', 1.07, 'explorationRiskMultiplier', 0.94, 'rareDropChanceMultiplier', 1.10),
        1,
        1
    )
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    summary = VALUES(summary),
    modifier_json = VALUES(modifier_json),
    weight = VALUES(weight),
    enabled = VALUES(enabled);
