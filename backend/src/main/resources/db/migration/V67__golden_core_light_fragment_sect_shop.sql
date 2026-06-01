INSERT INTO sect_shop_item (id, sect_level_required, item_template_id, cost_contribution, weekly_limit, enabled)
VALUES
    (9120, 4, 6028, 220, 2, 1)
ON DUPLICATE KEY UPDATE
    sect_level_required = VALUES(sect_level_required),
    item_template_id = VALUES(item_template_id),
    cost_contribution = VALUES(cost_contribution),
    weekly_limit = VALUES(weekly_limit),
    enabled = VALUES(enabled);
