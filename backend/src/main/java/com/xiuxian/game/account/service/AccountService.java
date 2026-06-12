package com.xiuxian.game.account.service;

import com.xiuxian.game.account.dto.AuthResponse;
import com.xiuxian.game.account.dto.LoginRequest;
import com.xiuxian.game.account.dto.RegisterRequest;
import com.xiuxian.game.common.security.AuditLogService;
import com.xiuxian.game.common.security.JwtService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private static final String USERNAME_PATTERN = "[A-Za-z0-9_]{3,20}";

    private final PlayerService playerService;
    private final JwtService jwtService;
    private final PasswordHashService passwordHashService;
    private final LoginRateLimitService loginRateLimitService;
    private final AuditLogService auditLogService;
    private final GameConfigService gameConfigService;

    public AccountService(
            PlayerService playerService,
            JwtService jwtService,
            PasswordHashService passwordHashService,
            LoginRateLimitService loginRateLimitService,
            AuditLogService auditLogService,
            GameConfigService gameConfigService
    ) {
        this.playerService = playerService;
        this.jwtService = jwtService;
        this.passwordHashService = passwordHashService;
        this.loginRateLimitService = loginRateLimitService;
        this.auditLogService = auditLogService;
        this.gameConfigService = gameConfigService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        validateCredentials(request.username(), request.password());
        if (playerService.findByUsername(request.username()) != null) {
            throw new BusinessException("账号已存在");
        }
        String nickname = normalizeNickname(request.nickname(), request.username());
        if (playerService.findByNickname(nickname) != null) {
            throw new BusinessException("道号已存在");
        }
        Player player;
        try {
            player = playerService.createPlayer(
                    request.username(),
                    passwordHashService.hash(request.password()),
                    nickname,
                    null
            );
        } catch (DuplicateKeyException exception) {
            throw new BusinessException("账号或道号已存在");
        }
        auditLogService.record("AUTH_REGISTER_SUCCESS", request.username(), "playerId=" + player.getId());
        return authResponse(player);
    }

    public AuthResponse login(LoginRequest request) {
        return login(request, null);
    }

    public AuthResponse login(LoginRequest request, String clientIp) {
        validateCredentials(request.username(), request.password());
        try {
            loginRateLimitService.assertAllowed(request.username(), clientIp);
        } catch (BusinessException exception) {
            auditLogService.record("AUTH_LOGIN_RATE_LIMITED", request.username(), "rateLimit=true");
            throw exception;
        }
        Player player = playerService.findByUsername(request.username());
        if (player == null || !passwordHashService.matches(request.password(), player.getPasswordHash())) {
            loginRateLimitService.recordFailure(request.username(), clientIp);
            auditLogService.record("AUTH_LOGIN_FAILURE", request.username(), "reason=bad_credentials");
            throw new BusinessException("账号或密码错误");
        }
        if (isBanned(player)) {
            auditLogService.record("AUTH_LOGIN_BANNED", request.username(),
                    "playerId=" + player.getId() + ";banStatus=" + player.getBanStatus());
            throw new BusinessException("账号已被封禁", "ACCOUNT_BANNED");
        }
        if (passwordHashService.needsRehash(player.getPasswordHash())) {
            playerService.updatePasswordHash(player.getId(), passwordHashService.hash(request.password()));
        }
        loginRateLimitService.recordSuccess(request.username(), clientIp);
        auditLogService.record("AUTH_LOGIN_SUCCESS", request.username(), "playerId=" + player.getId());
        return authResponse(player);
    }

    private AuthResponse authResponse(Player player) {
        return new AuthResponse(jwtService.issueToken(player.getId(), player.getUsername()), playerService.toProfile(player));
    }

    private void validateCredentials(String username, String password) {
        if (username == null || !username.matches(USERNAME_PATTERN)) {
            throw new BusinessException("账号只能包含 3-20 位字母、数字或下划线");
        }
        if (password == null || password.length() < 8) {
            throw new BusinessException("密码至少 8 位");
        }
    }

    private boolean isBanned(Player player) {
        String banStatus = player.getBanStatus();
        return banStatus != null && !banStatus.isBlank() && !"NORMAL".equals(banStatus);
    }

    private String normalizeNickname(String nickname, String username) {
        String normalized = nickname == null ? "" : nickname.trim();
        String resolved = normalized.isBlank() ? username : normalized;
        int maxNicknameLength = gameConfigService.requiredPositiveInt("account.max_nickname_length");
        if (resolved.length() > maxNicknameLength) {
            throw new BusinessException("道号需为 1 到 " + maxNicknameLength + " 字");
        }
        return resolved;
    }

}
