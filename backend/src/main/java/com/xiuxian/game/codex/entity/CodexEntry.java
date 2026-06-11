package com.xiuxian.game.codex.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("codex_entry")
public class CodexEntry {
    @TableId
    private Long id;
    private String entryType;
    private String targetType;
    private Long targetId;
    private String targetCode;
    private String name;
    private String description;
    private Integer sortOrder;
    private Integer visible;
    private Long unlockRuleGroupId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
