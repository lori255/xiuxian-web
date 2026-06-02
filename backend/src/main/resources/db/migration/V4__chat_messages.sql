CREATE TABLE IF NOT EXISTS chat_message (
    id BIGINT PRIMARY KEY,
    channel_type VARCHAR(24) NOT NULL,
    sender_player_id BIGINT NOT NULL,
    receiver_player_id BIGINT NULL,
    content VARCHAR(500) NOT NULL DEFAULT '',
    gift_item_template_id BIGINT NULL,
    gift_quantity INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    INDEX idx_chat_hall_time (channel_type, created_at),
    INDEX idx_chat_private_sender (sender_player_id, receiver_player_id, created_at),
    INDEX idx_chat_private_receiver (receiver_player_id, sender_player_id, created_at),
    CONSTRAINT fk_chat_sender FOREIGN KEY (sender_player_id) REFERENCES player(id),
    CONSTRAINT fk_chat_receiver FOREIGN KEY (receiver_player_id) REFERENCES player(id),
    CONSTRAINT fk_chat_gift_item FOREIGN KEY (gift_item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
