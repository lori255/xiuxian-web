CREATE TABLE IF NOT EXISTS player_sect_task (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    sect_id BIGINT NOT NULL,
    task_code VARCHAR(64) NOT NULL,
    task_date DATE NOT NULL,
    completed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_sect_task_day (player_id, task_code, task_date),
    INDEX idx_player_sect_task_date (player_id, task_date),
    INDEX idx_player_sect_task_sect (sect_id, task_date),
    CONSTRAINT fk_player_sect_task_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_sect_task_sect FOREIGN KEY (sect_id) REFERENCES sect(id),
    CONSTRAINT fk_player_sect_task_template FOREIGN KEY (task_code) REFERENCES sect_task_template(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
