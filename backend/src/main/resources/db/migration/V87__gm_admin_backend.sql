-- GM 后台管理系统核心表

-- 管理员账户表
CREATE TABLE IF NOT EXISTS admin_user (
    id BIGINT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(128) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'VIEWER',
    nickname VARCHAR(64) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    last_login_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_admin_user_role (role, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 审计日志表（admin_user_id 可为空，兼容以 player.role=ADMIN 直接操作的场景，不加外键约束）
CREATE TABLE IF NOT EXISTS admin_audit_log (
    id BIGINT PRIMARY KEY,
    admin_user_id BIGINT NULL,
    operation_type VARCHAR(32) NOT NULL,
    target_type VARCHAR(64) NOT NULL,
    target_id VARCHAR(128) NULL,
    target_code VARCHAR(128) NULL,
    request_summary TEXT NULL,
    before_data JSON NULL,
    after_data JSON NULL,
    result VARCHAR(32) NOT NULL,
    error_message TEXT NULL,
    ip_address VARCHAR(64) NULL,
    user_agent VARCHAR(512) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_admin (admin_user_id, created_at),
    INDEX idx_audit_target (target_type, target_code, created_at),
    INDEX idx_audit_operation (operation_type, created_at),
    INDEX idx_audit_result (result, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 配置草稿表（created_by/updated_by 记录操作者 player.id，不加外键，兼容 player 直接授权场景）
CREATE TABLE IF NOT EXISTS config_draft (
    id BIGINT PRIMARY KEY,
    config_type VARCHAR(64) NOT NULL,
    config_code VARCHAR(128) NOT NULL,
    draft_data JSON NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    created_by BIGINT NOT NULL,
    updated_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_config_draft (config_type, config_code),
    INDEX idx_config_draft_status (status, updated_at),
    INDEX idx_config_draft_creator (created_by, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 配置版本表
CREATE TABLE IF NOT EXISTS config_version (
    id BIGINT PRIMARY KEY,
    config_type VARCHAR(64) NOT NULL,
    config_code VARCHAR(128) NOT NULL,
    version_number INT NOT NULL,
    version_data JSON NOT NULL,
    operation_type VARCHAR(32) NOT NULL,
    published_by BIGINT NOT NULL,
    published_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_config_version_history (config_type, config_code, version_number),
    INDEX idx_config_version_time (published_at),
    INDEX idx_config_version_publisher (published_by, published_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 玩家 GM 备注表
CREATE TABLE IF NOT EXISTS player_gm_note (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    note_type VARCHAR(32) NOT NULL,
    content TEXT NOT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_player_gm_note (player_id, created_at),
    INDEX idx_player_gm_note_type (note_type, created_at),
    CONSTRAINT fk_player_gm_note_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 玩家封禁记录表
CREATE TABLE IF NOT EXISTS player_ban_record (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    ban_type VARCHAR(32) NOT NULL,
    reason TEXT NOT NULL,
    banned_by BIGINT NOT NULL,
    banned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    unbanned_by BIGINT NULL,
    unbanned_at DATETIME NULL,
    expires_at DATETIME NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    INDEX idx_player_ban_player (player_id, status),
    INDEX idx_player_ban_time (banned_at),
    CONSTRAINT fk_player_ban_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 为 player 表添加 ban_status 字段。
-- 部分已导入环境可能提前带有该列；MySQL 不支持 ADD COLUMN IF NOT EXISTS，
-- 因此用 information_schema + prepared statement 做兼容（与 V51 同惯例）。
SET @player_ban_status_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player'
      AND COLUMN_NAME = 'ban_status'
);
SET @player_ban_status_ddl = IF(
    @player_ban_status_exists = 0,
    'ALTER TABLE player ADD COLUMN ban_status VARCHAR(32) NOT NULL DEFAULT ''NORMAL'' AFTER role',
    'SELECT 1'
);
PREPARE player_ban_status_stmt FROM @player_ban_status_ddl;
EXECUTE player_ban_status_stmt;
DEALLOCATE PREPARE player_ban_status_stmt;

-- 为 player.ban_status 添加索引（同样做存在性兼容）
SET @player_ban_status_idx_exists = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player'
      AND INDEX_NAME = 'idx_player_ban_status'
);
SET @player_ban_status_idx_ddl = IF(
    @player_ban_status_idx_exists = 0,
    'ALTER TABLE player ADD INDEX idx_player_ban_status (ban_status)',
    'SELECT 1'
);
PREPARE player_ban_status_idx_stmt FROM @player_ban_status_idx_ddl;
EXECUTE player_ban_status_idx_stmt;
DEALLOCATE PREPARE player_ban_status_idx_stmt;
