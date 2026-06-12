package com.xiuxian.game.admin.controller;

import com.xiuxian.game.admin.dto.*;
import com.xiuxian.game.admin.service.AdminAuditActions;
import com.xiuxian.game.admin.service.AdminAuditService;
import com.xiuxian.game.admin.service.AdminConfigWorkflowService;
import com.xiuxian.game.admin.service.AdminResourceService;
import com.xiuxian.game.admin.web.RequestAuditContext;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.gm.service.GmAuthService;
import com.xiuxian.game.gm.service.GmAuthService.Permission;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/resources")
public class AdminResourceController {

    private final AdminResourceService adminResourceService;
    private final AdminConfigWorkflowService workflowService;
    private final AdminAuditService auditService;
    private final GmAuthService authService;

    public AdminResourceController(
            AdminResourceService adminResourceService,
            AdminConfigWorkflowService workflowService,
            AdminAuditService auditService,
            GmAuthService authService
    ) {
        this.adminResourceService = adminResourceService;
        this.workflowService = workflowService;
        this.auditService = auditService;
        this.authService = authService;
    }

    // ---- 列表 / 详情 ----

    @GetMapping("/types")
    public ApiResponse<List<AdminResourceTypeResponse>> types(@CurrentPlayerId Long playerId) {
        authService.require(playerId, Permission.VIEW);
        return ApiResponse.ok(adminResourceService.types());
    }

    @GetMapping("/{type}")
    public ApiResponse<List<AdminResourceResponse>> resources(@CurrentPlayerId Long playerId, @PathVariable String type) {
        authService.require(playerId, Permission.VIEW);
        return ApiResponse.ok(adminResourceService.resources(type));
    }

    // ---- 直接新增 / 编辑（保留旧入口，补审计）----

    @PostMapping("/{type}")
    public ApiResponse<AdminResourceResponse> create(
            @CurrentPlayerId Long playerId,
            @PathVariable String type,
            @RequestBody Map<String, Object> payload,
            HttpServletRequest http
    ) {
        authService.require(playerId, Permission.CONFIG_EDIT);
        String ip = RequestAuditContext.clientIp(http);
        String ua = RequestAuditContext.userAgent(http);
        try {
            AdminResourceResponse created = adminResourceService.create(type, payload);
            auditService.logSuccess(playerId, AdminAuditActions.CREATE_CONFIG, type, null, created.code(),
                    "新增配置", null, payload, ip, ua);
            return ApiResponse.ok(created);
        } catch (RuntimeException e) {
            auditService.logFailure(playerId, AdminAuditActions.CREATE_CONFIG, type, null, null,
                    "新增配置", e.getMessage(), ip, ua);
            throw e;
        }
    }

    @PutMapping("/{type}/{code}")
    public ApiResponse<AdminResourceResponse> update(
            @CurrentPlayerId Long playerId,
            @PathVariable String type,
            @PathVariable String code,
            @RequestBody Map<String, Object> payload,
            HttpServletRequest http
    ) {
        authService.require(playerId, Permission.CONFIG_EDIT);
        String ip = RequestAuditContext.clientIp(http);
        String ua = RequestAuditContext.userAgent(http);
        Map<String, Object> before = adminResourceService.currentPayload(type, code);
        try {
            AdminResourceResponse updated = adminResourceService.update(type, code, payload);
            auditService.logSuccess(playerId, AdminAuditActions.UPDATE_CONFIG, type, null, code,
                    "编辑配置", before, payload, ip, ua);
            return ApiResponse.ok(updated);
        } catch (RuntimeException e) {
            auditService.logFailure(playerId, AdminAuditActions.UPDATE_CONFIG, type, null, code,
                    "编辑配置", e.getMessage(), ip, ua);
            throw e;
        }
    }

    @PostMapping("/reload")
    public ApiResponse<List<AdminResourceTypeResponse>> reload(@CurrentPlayerId Long playerId) {
        authService.require(playerId, Permission.VIEW);
        return ApiResponse.ok(adminResourceService.reload());
    }

    // ---- 启用 / 禁用 ----

    @PutMapping("/{type}/{code}/enabled")
    public ApiResponse<Void> setEnabled(
            @CurrentPlayerId Long playerId,
            @PathVariable String type,
            @PathVariable String code,
            @Valid @RequestBody ToggleEnabledRequest request,
            HttpServletRequest http
    ) {
        authService.require(playerId, Permission.CONFIG_EDIT);
        workflowService.setEnabled(playerId, type, code, request.enabled(),
                RequestAuditContext.clientIp(http), RequestAuditContext.userAgent(http));
        return ApiResponse.ok(null);
    }

    // ---- 草稿 ----

    @GetMapping("/{type}/{code}/draft")
    public ApiResponse<ConfigDraftResponse> getDraft(
            @CurrentPlayerId Long playerId, @PathVariable String type, @PathVariable String code) {
        authService.require(playerId, Permission.VIEW);
        return ApiResponse.ok(workflowService.getDraft(type, code));
    }

    @PostMapping("/{type}/{code}/draft")
    public ApiResponse<ConfigDraftResponse> saveDraft(
            @CurrentPlayerId Long playerId,
            @PathVariable String type,
            @PathVariable String code,
            @Valid @RequestBody SaveDraftRequest request,
            HttpServletRequest http
    ) {
        authService.require(playerId, Permission.CONFIG_EDIT);
        return ApiResponse.ok(workflowService.saveDraft(playerId, type, code, request.data(),
                RequestAuditContext.clientIp(http), RequestAuditContext.userAgent(http)));
    }

    // ---- 校验 ----

    @PostMapping("/{type}/{code}/validate")
    public ApiResponse<ValidateResponse> validate(
            @CurrentPlayerId Long playerId,
            @PathVariable String type,
            @PathVariable String code,
            @Valid @RequestBody SaveDraftRequest request
    ) {
        authService.require(playerId, Permission.CONFIG_EDIT);
        return ApiResponse.ok(workflowService.validate(type, code, request.data()));
    }

    // ---- 发布 ----

    @PostMapping("/{type}/{code}/publish")
    public ApiResponse<Void> publish(
            @CurrentPlayerId Long playerId,
            @PathVariable String type,
            @PathVariable String code,
            @RequestBody(required = false) PublishRequest request,
            HttpServletRequest http
    ) {
        authService.require(playerId, Permission.CONFIG_PUBLISH);
        workflowService.publish(playerId, type, code, request == null ? null : request.note(),
                RequestAuditContext.clientIp(http), RequestAuditContext.userAgent(http));
        return ApiResponse.ok(null);
    }

    // ---- 版本 ----

    @GetMapping("/{type}/{code}/versions")
    public ApiResponse<List<ConfigVersionResponse>> versions(
            @CurrentPlayerId Long playerId, @PathVariable String type, @PathVariable String code) {
        authService.require(playerId, Permission.VIEW);
        return ApiResponse.ok(workflowService.listVersions(type, code));
    }

    @GetMapping("/{type}/{code}/versions/{versionNumber}")
    public ApiResponse<ConfigVersionResponse> version(
            @CurrentPlayerId Long playerId, @PathVariable String type, @PathVariable String code,
            @PathVariable Integer versionNumber) {
        authService.require(playerId, Permission.VIEW);
        return ApiResponse.ok(workflowService.getVersion(type, code, versionNumber));
    }

    // ---- 回滚 ----

    @PostMapping("/{type}/{code}/versions/{versionNumber}/rollback")
    public ApiResponse<Void> rollback(
            @CurrentPlayerId Long playerId,
            @PathVariable String type,
            @PathVariable String code,
            @PathVariable Integer versionNumber,
            HttpServletRequest http
    ) {
        authService.require(playerId, Permission.CONFIG_ROLLBACK);
        workflowService.rollback(playerId, type, code, versionNumber,
                RequestAuditContext.clientIp(http), RequestAuditContext.userAgent(http));
        return ApiResponse.ok(null);
    }

    // ---- diff ----

    @GetMapping("/{type}/{code}/diff")
    public ApiResponse<ConfigDiffResponse> diff(
            @CurrentPlayerId Long playerId, @PathVariable String type, @PathVariable String code) {
        authService.require(playerId, Permission.VIEW);
        return ApiResponse.ok(workflowService.diff(type, code));
    }
}
