package com.xiuxian.game.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.admin.dto.AuditLogResponse;
import com.xiuxian.game.admin.entity.AdminAuditLog;
import com.xiuxian.game.admin.mapper.AdminAuditLogMapper;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 统一的后台审计日志服务，所有高风险写操作（配置发布/回滚、GM 发奖/封禁等）落库 admin_audit_log。
 * 审计写库失败仅告警，不阻断主业务事务。
 */
@Service
public class AdminAuditService {

    private static final Logger log = LoggerFactory.getLogger(AdminAuditService.class);
    private final AdminAuditLogMapper auditLogMapper;
    private final ObjectMapper objectMapper;

    public AdminAuditService(AdminAuditLogMapper auditLogMapper, ObjectMapper objectMapper) {
        this.auditLogMapper = auditLogMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void log(
            Long adminUserId,
            String operationType,
            String targetType,
            String targetId,
            String targetCode,
            String requestSummary,
            Object beforeData,
            Object afterData,
            String result,
            String errorMessage,
            String ipAddress,
            String userAgent
    ) {
        try {
            AdminAuditLog record = new AdminAuditLog();
            record.setId(IdWorker.getId());
            record.setAdminUserId(adminUserId);
            record.setOperationType(operationType);
            record.setTargetType(targetType);
            record.setTargetId(targetId);
            record.setTargetCode(targetCode);
            record.setRequestSummary(requestSummary);
            record.setBeforeData(beforeData == null ? null : toJson(beforeData));
            record.setAfterData(afterData == null ? null : toJson(afterData));
            record.setResult(result);
            record.setErrorMessage(errorMessage);
            record.setIpAddress(ipAddress);
            record.setUserAgent(truncate(userAgent, 512));
            record.setCreatedAt(LocalDateTime.now());
            auditLogMapper.insert(record);
        } catch (Exception e) {
            log.error("Failed to write audit log: operationType={}, targetType={}, targetCode={}",
                    operationType, targetType, targetCode, e);
        }
    }

    public void logSuccess(
            Long adminUserId,
            String operationType,
            String targetType,
            String targetId,
            String targetCode,
            String requestSummary,
            Object beforeData,
            Object afterData,
            String ipAddress,
            String userAgent
    ) {
        log(adminUserId, operationType, targetType, targetId, targetCode, requestSummary,
                beforeData, afterData, "SUCCESS", null, ipAddress, userAgent);
    }

    public void logFailure(
            Long adminUserId,
            String operationType,
            String targetType,
            String targetId,
            String targetCode,
            String requestSummary,
            String errorMessage,
            String ipAddress,
            String userAgent
    ) {
        log(adminUserId, operationType, targetType, targetId, targetCode, requestSummary,
                null, null, "FAILURE", errorMessage, ipAddress, userAgent);
    }

    /** 分页查询审计日志，支持按操作类型/目标类型/操作者过滤。 */
    public IPage<AuditLogResponse> query(int page, int size, String operationType, String targetType, Long operatorId) {
        LambdaQueryWrapper<AdminAuditLog> wrapper = new LambdaQueryWrapper<AdminAuditLog>()
                .orderByDesc(AdminAuditLog::getCreatedAt);
        if (operationType != null && !operationType.isBlank()) {
            wrapper.eq(AdminAuditLog::getOperationType, operationType);
        }
        if (targetType != null && !targetType.isBlank()) {
            wrapper.eq(AdminAuditLog::getTargetType, targetType);
        }
        if (operatorId != null) {
            wrapper.eq(AdminAuditLog::getAdminUserId, operatorId);
        }
        return auditLogMapper.selectPage(Page.of(page, size), wrapper).convert(this::toResponse);
    }

    private AuditLogResponse toResponse(AdminAuditLog r) {
        return new AuditLogResponse(r.getId(), r.getAdminUserId(), r.getOperationType(), r.getTargetType(),
                r.getTargetId(), r.getTargetCode(), r.getRequestSummary(), r.getBeforeData(), r.getAfterData(),
                r.getResult(), r.getErrorMessage(), r.getIpAddress(), r.getUserAgent(), r.getCreatedAt());
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
