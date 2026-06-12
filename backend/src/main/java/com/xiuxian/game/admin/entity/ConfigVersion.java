package com.xiuxian.game.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("config_version")
public class ConfigVersion {
    @TableId
    private Long id;
    private String configType;
    private String configCode;
    private Integer versionNumber;
    private String versionData;
    private String operationType;
    private Long publishedBy;
    private LocalDateTime publishedAt;
}
