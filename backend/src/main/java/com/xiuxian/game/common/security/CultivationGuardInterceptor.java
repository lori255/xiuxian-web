package com.xiuxian.game.common.security;

import com.xiuxian.game.player.service.PlayerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 统一闭关守卫：闭关（CULTIVATING）期间拒绝一切会改变玩家状态的写请求
 * （POST/PUT/PATCH/DELETE）。少数自助 / 运营 / 社交端点豁免。
 *
 * <p>集中在此处校验后，新增写端点默认即受保护，无需在各 service 手动调用
 * {@code requireNotInCultivation}。
 */
@Component
public class CultivationGuardInterceptor implements HandlerInterceptor {

    // 豁免前缀：登录注册、闭关自身（开始/出关/突破）、聊天（大厅+私聊）、管理后台。
    private static final Set<String> ALLOWED_PREFIXES = Set.of(
            "/api/auth/",
            "/api/cultivation/",
            "/api/chat/",
            "/api/admin/"
    );

    // 豁免具体路径：管理员运营 / 只读战斗模拟。
    private static final Set<String> ALLOWED_EXACT = Set.of(
            "/api/world/refresh-today",
            "/api/battle/training/simulate"
    );

    private final JwtService jwtService;
    private final PlayerService playerService;

    public CultivationGuardInterceptor(JwtService jwtService, PlayerService playerService) {
        this.jwtService = jwtService;
        this.playerService = playerService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (isReadMethod(request.getMethod()) || isAllowed(request.getRequestURI())) {
            return true;
        }
        Long playerId = jwtService.requirePlayerId(request.getHeader("Authorization"));
        playerService.requireNotInCultivation(playerId);
        return true;
    }

    private boolean isReadMethod(String method) {
        return HttpMethod.GET.matches(method)
                || HttpMethod.HEAD.matches(method)
                || HttpMethod.OPTIONS.matches(method);
    }

    private boolean isAllowed(String path) {
        if (ALLOWED_EXACT.contains(path)) {
            return true;
        }
        for (String prefix : ALLOWED_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
