UPDATE player p
JOIN (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY nickname ORDER BY id) AS duplicate_order
    FROM player
) ranked ON p.id = ranked.id
SET p.nickname = CONCAT('道号已重置_', p.id)
WHERE ranked.duplicate_order > 1;

ALTER TABLE player
    ADD UNIQUE KEY uk_player_nickname (nickname);
