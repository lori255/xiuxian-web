package com.xiuxian.game.chat.entity;

import com.baomidou.mybatisplus.annotation.TableId;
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
    private Integer deleted;
}
