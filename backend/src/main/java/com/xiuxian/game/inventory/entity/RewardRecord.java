package com.xiuxian.game.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("reward_record")
public class RewardRecord {
    @TableId
    private Long id;
    private Long playerId;
    private String sourceType;
    private String sourceId;
    private String rewardJson;
    private LocalDateTime createdAt;
}
