package com.xiuxian.game.chat.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("chat_message")
public class ChatMessage {
    @TableId
    private Long id;
    private String channelType;
    private Long senderPlayerId;
    private Long receiverPlayerId;
    private String content;
    private Long giftItemTemplateId;
    private Integer giftQuantity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 显式标注软删除字段，避免依赖全局配置
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;
}
