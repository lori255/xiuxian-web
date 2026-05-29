ALTER TABLE player_equipment
    ADD COLUMN durability INT NOT NULL DEFAULT 100 AFTER affix_json,
    ADD COLUMN max_durability INT NOT NULL DEFAULT 100 AFTER durability;

UPDATE player_equipment
SET durability = 100,
    max_durability = 100
WHERE durability IS NULL
   OR max_durability IS NULL;
