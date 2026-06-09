-- 修复聊天消息表 sender_player_id 字段允许为 NULL
-- 原因: 系统广播消息（如世界boss通知）没有发送者

-- 1. 删除外键约束
ALTER TABLE chat_message DROP FOREIGN KEY fk_chat_sender;

-- 2. 修改字段为可空
ALTER TABLE chat_message MODIFY COLUMN sender_player_id BIGINT NULL;

-- 3. 重新创建外键约束（允许NULL）
ALTER TABLE chat_message
ADD CONSTRAINT fk_chat_sender
FOREIGN KEY (sender_player_id) REFERENCES player(id);
