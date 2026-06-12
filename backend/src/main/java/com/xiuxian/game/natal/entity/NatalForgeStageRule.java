package com.xiuxian.game.natal.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("natal_forge_stage_rule")
public class NatalForgeStageRule {
    @TableId
    private Integer stage;
    private Integer successPercent;
    private Integer mainMaterialCount;
    private Integer auxMaterialCount;
    private Integer spiritStoneCost;
    private Integer failRefundHalf;
    private LocalDateTime updatedAt;
}
