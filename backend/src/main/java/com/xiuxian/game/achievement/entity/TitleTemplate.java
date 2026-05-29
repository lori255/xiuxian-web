package com.xiuxian.game.achievement.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("title_template")
public class TitleTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String rarity;
    private String attrJson;
    private String sourceText;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
