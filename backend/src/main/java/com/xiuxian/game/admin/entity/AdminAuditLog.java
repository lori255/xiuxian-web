package com.xiuxian.game.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName(value = "admin_audit_log", autoResultMap = true)
public class AdminAuditLog {
    @TableId
    private Long id;
    private Long adminUserId;
    private String operationType;
    private String targetType;
    private String targetId;
    private String targetCode;
    private String requestSummary;
    private String beforeData;
    private String afterData;
    private String result;
    private String errorMessage;
    private String ipAddress;
    private String userAgent;
    private LocalDateTime createdAt;
}
