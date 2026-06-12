package com.xiuxian.game.account.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.account.dto.LoginRequest;
import com.xiuxian.game.account.dto.RegisterRequest;
import com.xiuxian.game.common.security.AuditLogService;
import com.xiuxian.game.common.security.JwtService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.support.GameConfigStub;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountServiceTest {

    private PlayerService playerService;
    private PasswordHashService passwordHashService;
    private LoginRateLimitService loginRateLimitService;
    private AuditLogService auditLogService;
    private AccountService accountService;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        passwordHashService = mock(PasswordHashService.class);
        loginRateLimitService = mock(LoginRateLimitService.class);
        auditLogService = mock(AuditLogService.class);
        accountService = new AccountService(
                playerService,
                new JwtService("xiuxian-game", "test-secret-for-account-service-test", 120),
                passwordHashService,
                loginRateLimitService,
                auditLogService,
                GameConfigStub.create()
        );
    }

    @Test
    void loginChecksRateLimitBeforePasswordValidation() {
        LoginRequest request = new LoginRequest("tester", "password123");
        when(playerService.findByUsername("tester")).thenReturn(player());
        when(passwordHashService.matches("password123", "{bcrypt}hash")).thenReturn(false);

        assertThatThrownBy(() -> accountService.login(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("账号或密码错误");

        verify(loginRateLimitService).assertAllowed("tester", null);
        verify(loginRateLimitService).recordFailure("tester", null);
        verify(loginRateLimitService, never()).recordSuccess("tester", null);
        verify(auditLogService).record("AUTH_LOGIN_FAILURE", "tester", "reason=bad_credentials");
    }

    @Test
    void loginClearsRateLimitOnSuccess() {
        LoginRequest request = new LoginRequest("tester", "password123");
        Player player = player();
        when(playerService.findByUsername("tester")).thenReturn(player);
        when(passwordHashService.matches("password123", "{bcrypt}hash")).thenReturn(true);
        when(playerService.toProfile(player)).thenReturn(null);

        accountService.login(request);

        verify(loginRateLimitService).assertAllowed("tester", null);
        verify(loginRateLimitService, never()).recordFailure("tester");
        verify(loginRateLimitService).recordSuccess("tester", null);
        verify(auditLogService).record("AUTH_LOGIN_SUCCESS", "tester", "playerId=1");
    }

    @Test
    void loginRejectsBannedPlayerAfterPasswordMatches() {
        LoginRequest request = new LoginRequest("tester", "password123");
        Player player = player();
        player.setBanStatus("BANNED");
        when(playerService.findByUsername("tester")).thenReturn(player);
        when(passwordHashService.matches("password123", "{bcrypt}hash")).thenReturn(true);

        assertThatThrownBy(() -> accountService.login(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("账号已被封禁");

        verify(loginRateLimitService).assertAllowed("tester", null);
        verify(loginRateLimitService, never()).recordSuccess("tester", null);
        verify(auditLogService).record("AUTH_LOGIN_BANNED", "tester", "playerId=1;banStatus=BANNED");
    }

    @Test
    void registerIgnoresClientSpiritRootAndLetsPlayerServiceRollIt() {
        RegisterRequest request = new RegisterRequest("tester", "password123", "青云", "CHAOS");
        Player player = player();
        when(passwordHashService.hash("password123")).thenReturn("{bcrypt}new");
        when(playerService.createPlayer("tester", "{bcrypt}new", "青云", null)).thenReturn(player);
        when(playerService.toProfile(player)).thenReturn(null);

        accountService.register(request);

        verify(playerService).findByNickname("青云");
        verify(playerService).createPlayer("tester", "{bcrypt}new", "青云", null);
        verify(auditLogService).record("AUTH_REGISTER_SUCCESS", "tester", "playerId=1");
    }

    @Test
    void registerRejectsDuplicateNickname() {
        RegisterRequest request = new RegisterRequest("tester", "password123", "青云", "RANDOM");
        when(playerService.findByNickname("青云")).thenReturn(player());

        assertThatThrownBy(() -> accountService.register(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("道号已存在");

        verify(playerService, never()).createPlayer("tester", "{bcrypt}new", "青云", null);
        verify(auditLogService, never()).record("AUTH_REGISTER_SUCCESS", "tester", "playerId=1");
    }

    @Test
    void registerRejectsOverlongNicknameBeforeDatabaseWrite() {
        RegisterRequest request = new RegisterRequest("tester", "password123", "一二三四五六七八九十一二三四五六七八九十一", "RANDOM");

        assertThatThrownBy(() -> accountService.register(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("道号需为 1 到 20 字");

        verify(playerService, never()).createPlayer("tester", "{bcrypt}new", request.nickname(), null);
    }

    private Player player() {
        Player player = new Player();
        player.setId(1L);
        player.setUsername("tester");
        player.setPasswordHash("{bcrypt}hash");
        return player;
    }
}
