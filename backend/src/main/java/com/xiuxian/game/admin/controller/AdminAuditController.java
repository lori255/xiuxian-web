package com.xiuxian.game.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xiuxian.game.admin.dto.AuditLogResponse;
import com.xiuxian.game.admin.service.AdminAuditService;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.gm.service.GmAuthService;
import com.xiuxian.game.gm.service.GmAuthService.Permission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditController {

    private final AdminAuditService auditService;
    private final GmAuthService authService;

    public AdminAuditController(AdminAuditService auditService, GmAuthService authService) {
        this.auditService = auditService;
        this.authService = authService;
    }

    @GetMapping
    public ApiResponse<IPage<AuditLogResponse>> query(
            @CurrentPlayerId Long playerId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) Long operatorId
    ) {
        authService.require(playerId, Permission.VIEW);
        return ApiResponse.ok(auditService.query(page, size, operationType, targetType, operatorId));
    }
}
