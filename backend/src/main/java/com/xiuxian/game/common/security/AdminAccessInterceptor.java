package com.xiuxian.game.common.security;

import com.xiuxian.game.common.web.ForbiddenException;
import com.xiuxian.game.player.service.PlayerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminAccessInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;
    private final PlayerService playerService;

    public AdminAccessInterceptor(JwtService jwtService, PlayerService playerService) {
        this.jwtService = jwtService;
        this.playerService = playerService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Long playerId = jwtService.requirePlayerId(request.getHeader("Authorization"));
        if (!playerService.isAdmin(playerId)) {
            throw new ForbiddenException("仅管理员可访问后台接口");
        }
        return true;
    }
}
