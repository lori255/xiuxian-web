package com.xiuxian.game.gm.service;

import com.xiuxian.game.common.web.ForbiddenException;
import com.xiuxian.game.player.service.PlayerService;
import org.springframework.stereotype.Service;

/**
 * 后台权限校验。
 *
 * <p>本期采用 player.role=ADMIN 二分作为门禁：所有管理员拥有全部权限。
 * 但调用点已按语义区分 {@link Permission}，便于将来改为真正的分级（只读/GM/配置编辑/发布/回滚/超管）
 * 而无需改动各 controller 的调用方式——届时只需让 {@link #require} 按 role 等级判定即可。
 */
@Service
public class GmAuthService {

    public enum Permission {
        VIEW,
        GM_OP,
        CONFIG_EDIT,
        CONFIG_PUBLISH,
        CONFIG_ROLLBACK,
        SUPER
    }

    private final PlayerService playerService;

    public GmAuthService(PlayerService playerService) {
        this.playerService = playerService;
    }

    public void requireAdmin(Long playerId) {
        if (!playerService.isAdmin(playerId)) {
            throw new ForbiddenException("需要管理员权限");
        }
    }

    /**
     * 校验当前操作者是否具备某项权限。本期所有权限等价于 isAdmin；分级点已预留。
     */
    public void require(Long playerId, Permission permission) {
        requireAdmin(playerId);
    }
}
