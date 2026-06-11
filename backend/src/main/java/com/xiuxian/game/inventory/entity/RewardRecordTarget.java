package com.xiuxian.game.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("reward_record_target")
public class RewardRecordTarget {
    @TableId
    private Long id;
    private Long rewardRecordId;
    private Long playerId;
    private String targetType;
    private Long targetId;
    private String targetCode;
    private Integer quantity;
    private String bindType;
    private Long sourceRuleId;
    private Long sourceRuleItemId;
    private String sourceDropMode;
    private String dropOwnerType;
    private Long dropOwnerId;
    private String dropOwnerCode;
    private LocalDateTime createdAt;
}
