-- 添加版本字段以支持乐观锁
-- 影响核心实体：player, player_item, market_listing, market_buy_order

ALTER TABLE player
ADD COLUMN version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号';

ALTER TABLE player_item
ADD COLUMN version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号';

ALTER TABLE market_listing
ADD COLUMN version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号';

ALTER TABLE market_buy_order
ADD COLUMN version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号';

-- 为战斗房间状态表添加版本字段
ALTER TABLE battle_room_state
ADD COLUMN version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号';
