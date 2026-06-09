package com.xiuxian.game.player.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("skill_manual")
public class SkillManual {
    @TableId
    private Long id;
    private Long skillId;
    private Long itemTemplateId;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
