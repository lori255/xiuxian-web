-- V58 游商技能书池按境界拆分，避免所有技能书共用一个总池导致高阶概率失真。

UPDATE merchant_offer_template offer
JOIN skill_manual sm ON sm.item_template_id = offer.item_template_id
JOIN skill s ON s.id = sm.skill_id
SET offer.pool_code = CASE s.realm_required
        WHEN 'NASCHANT_SOUL' THEN 'SKILL_MANUAL_NASCHANT_SOUL'
        WHEN 'GOLDEN_CORE' THEN 'SKILL_MANUAL_GOLDEN_CORE'
        WHEN 'FOUNDATION' THEN 'SKILL_MANUAL_FOUNDATION'
        ELSE 'SKILL_MANUAL_QI_REFINING'
    END,
    offer.pool_chance_percent = CASE s.realm_required
        WHEN 'NASCHANT_SOUL' THEN 3
        WHEN 'GOLDEN_CORE' THEN 8
        WHEN 'FOUNDATION' THEN 18
        ELSE 30
    END,
    offer.stock_limit = 1,
    offer.rarity_weight = CASE s.realm_required
        WHEN 'NASCHANT_SOUL' THEN 2
        WHEN 'GOLDEN_CORE' THEN 6
        WHEN 'FOUNDATION' THEN 18
        ELSE 40
    END,
    offer.sort_order = CASE s.realm_required
        WHEN 'NASCHANT_SOUL' THEN 9000
        WHEN 'GOLDEN_CORE' THEN 8000
        WHEN 'FOUNDATION' THEN 7000
        ELSE 6000
    END + s.id,
    offer.enabled = 1
WHERE offer.offer_type = 'DAILY_SPECIAL'
  AND offer.enabled = 1;
