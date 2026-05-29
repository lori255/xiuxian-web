package com.xiuxian.game.account.service;

import com.xiuxian.game.account.dto.AuthResponse;
import com.xiuxian.game.account.dto.LoginRequest;
import com.xiuxian.game.account.dto.RegisterRequest;
import com.xiuxian.game.common.security.JwtService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final PlayerService playerService;
    private final JwtService jwtService;
    private final PasswordHashService passwordHashService;

    public AccountService(PlayerService playerService, JwtService jwtService, PasswordHashService passwordHashService) {
        this.playerService = playerService;
        this.jwtService = jwtService;
        this.passwordHashService = passwordHashService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        validateCredentials(request.username(), request.password());
        if (playerService.findByUsername(request.username()) != null) {
            throw new BusinessException("账号已存在");
        }
        Player player = playerService.createPlayer(
                request.username(),
                passwordHashService.hash(request.password()),
                request.nickname(),
                request.spiritRoot()
        );
        return authResponse(player);
    }

    public AuthResponse login(LoginRequest request) {
        validateCredentials(request.username(), request.password());
        Player player = playerService.findByUsername(request.username());
        if (player == null || !passwordHashService.matches(request.password(), player.getPasswordHash())) {
            throw new BusinessException("账号或密码错误");
        }
        if (passwordHashService.needsRehash(player.getPasswordHash())) {
            playerService.updatePasswordHash(player.getId(), passwordHashService.hash(request.password()));
        }
        return authResponse(player);
    }

    private AuthResponse authResponse(Player player) {
        return new AuthResponse(jwtService.issueToken(player.getId(), player.getUsername()), playerService.toProfile(player));
    }

    private void validateCredentials(String username, String password) {
        if (username == null || username.length() < 3 || password == null || password.length() < 6) {
            throw new BusinessException("账号至少 3 位，密码至少 6 位");
        }
    }

}
