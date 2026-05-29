UPDATE world_state_template
SET modifier_json = JSON_OBJECT(
        'cultivationRateMultiplier', 1.12,
        'battleRewardMultiplier', 1.00,
        'explorationRewardMultiplier', 1.00,
        'explorationRiskMultiplier', 0.95,
        'rareDropChanceMultiplier', 1.00
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'AURA_TIDE';

UPDATE world_state_template
SET modifier_json = JSON_OBJECT(
        'cultivationRateMultiplier', 0.98,
        'battleRewardMultiplier', 1.12,
        'explorationRewardMultiplier', 1.00,
        'explorationRiskMultiplier', 1.15,
        'rareDropChanceMultiplier', 1.18
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'BEAST_RESTLESS';

UPDATE world_state_template
SET modifier_json = JSON_OBJECT(
        'cultivationRateMultiplier', 1.00,
        'battleRewardMultiplier', 1.00,
        'explorationRewardMultiplier', 1.10,
        'explorationRiskMultiplier', 0.90,
        'rareDropChanceMultiplier', 1.05
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'MARKET_BOOM';

UPDATE world_state_template
SET modifier_json = JSON_OBJECT(
        'cultivationRateMultiplier', 1.03,
        'battleRewardMultiplier', 1.00,
        'explorationRewardMultiplier', 1.15,
        'explorationRiskMultiplier', 0.85,
        'rareDropChanceMultiplier', 1.30
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'SECRET_REALM_GLOW';

UPDATE world_state_template
SET modifier_json = JSON_OBJECT(
        'cultivationRateMultiplier', 1.00,
        'battleRewardMultiplier', 1.00,
        'explorationRewardMultiplier', 1.00,
        'explorationRiskMultiplier', 1.00,
        'rareDropChanceMultiplier', 1.00
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'CALM_SKY';
