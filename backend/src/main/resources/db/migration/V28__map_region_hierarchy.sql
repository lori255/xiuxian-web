ALTER TABLE map_region
    ADD COLUMN parent_id BIGINT NULL AFTER code,
    ADD COLUMN hierarchy_type VARCHAR(32) NOT NULL DEFAULT 'ZONE' AFTER name,
    ADD COLUMN sort_order INT NOT NULL DEFAULT 0 AFTER description,
    ADD INDEX idx_map_region_parent (parent_id, hierarchy_type, sort_order),
    ADD CONSTRAINT fk_map_region_parent FOREIGN KEY (parent_id) REFERENCES map_region(id);

INSERT INTO map_region (id, code, parent_id, name, hierarchy_type, region_type, min_realm, cultivation_rate, risk_level, description, sort_order)
VALUES (1001, 'EASTERN_WILDERNESS', NULL, '东荒', 'CONTINENT', 'CONTINENT', 'QI_REFINING', 1.00, 1, '新入道者最常活动的大洲，宗门、坊市和外围险地交错。', 10)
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

UPDATE map_region
SET parent_id = 1001,
    hierarchy_type = 'ZONE',
    name = CASE id
        WHEN 2001 THEN '青云平原'
        WHEN 2002 THEN '百草灵田'
        WHEN 2003 THEN '迷雾林'
        WHEN 2004 THEN '临时洞府'
        WHEN 2005 THEN '落日山脉'
        ELSE name
    END,
    description = CASE id
        WHEN 2001 THEN '青云宗外缘平原，外门弟子、散修坊市和基础修行线索集中于此。'
        WHEN 2005 THEN '断碑遗迹所在山脉，危险与机缘并存。'
        ELSE description
    END,
    sort_order = CASE id
        WHEN 2001 THEN 20
        WHEN 2002 THEN 30
        WHEN 2003 THEN 40
        WHEN 2004 THEN 50
        WHEN 2005 THEN 60
        ELSE sort_order
    END
WHERE id IN (2001, 2002, 2003, 2004, 2005);
