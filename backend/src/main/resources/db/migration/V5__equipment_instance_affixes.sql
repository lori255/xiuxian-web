ALTER TABLE player_equipment
    ADD COLUMN level TINYINT NOT NULL DEFAULT 1 AFTER item_template_id,
    ADD COLUMN affix_json JSON NULL AFTER level;

UPDATE player_equipment
SET affix_json = JSON_OBJECT()
WHERE affix_json IS NULL;

ALTER TABLE player_equipment
    MODIFY COLUMN affix_json JSON NOT NULL;
