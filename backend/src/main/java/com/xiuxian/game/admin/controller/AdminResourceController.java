package com.xiuxian.game.admin.controller;

import com.xiuxian.game.admin.dto.AdminResourceResponse;
import com.xiuxian.game.admin.dto.AdminResourceTypeResponse;
import com.xiuxian.game.admin.service.AdminResourceService;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.common.web.ForbiddenException;
import com.xiuxian.game.player.service.PlayerService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/resources")
public class AdminResourceController {

    private final AdminResourceService adminResourceService;
    private final PlayerService playerService;

    public AdminResourceController(AdminResourceService adminResourceService, PlayerService playerService) {
        this.adminResourceService = adminResourceService;
        this.playerService = playerService;
    }

    @GetMapping("/types")
    public ApiResponse<List<AdminResourceTypeResponse>> types(@CurrentPlayerId Long playerId) {
        requireAdmin(playerId);
        return ApiResponse.ok(adminResourceService.types());
    }

    @GetMapping("/{type}")
    public ApiResponse<List<AdminResourceResponse>> resources(@CurrentPlayerId Long playerId, @PathVariable String type) {
        requireAdmin(playerId);
        return ApiResponse.ok(adminResourceService.resources(type));
    }

    @PostMapping("/{type}")
    public ApiResponse<AdminResourceResponse> create(@CurrentPlayerId Long playerId, @PathVariable String type, @RequestBody Map<String, Object> payload) {
        requireAdmin(playerId);
        return ApiResponse.ok(adminResourceService.create(type, payload));
    }

    @PutMapping("/{type}/{code}")
    public ApiResponse<AdminResourceResponse> update(
            @CurrentPlayerId Long playerId,
            @PathVariable String type,
            @PathVariable String code,
            @RequestBody Map<String, Object> payload
    ) {
        requireAdmin(playerId);
        return ApiResponse.ok(adminResourceService.update(type, code, payload));
    }

    @PostMapping("/reload")
    public ApiResponse<List<AdminResourceTypeResponse>> reload(@CurrentPlayerId Long playerId) {
        requireAdmin(playerId);
        return ApiResponse.ok(adminResourceService.reload());
    }

    private void requireAdmin(Long playerId) {
        if (!playerService.isAdmin(playerId)) {
            throw new ForbiddenException("仅管理员可查看资源目录");
        }
    }
}
