package com.xiuxian.game.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.player.service.PlayerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CultivationGuardInterceptorTest {

    private JwtService jwtService;
    private PlayerService playerService;
    private CultivationGuardInterceptor interceptor;
    private HttpServletResponse response;

    @BeforeEach
    void setUp() {
        jwtService = mock(JwtService.class);
        playerService = mock(PlayerService.class);
        interceptor = new CultivationGuardInterceptor(jwtService, playerService);
        response = mock(HttpServletResponse.class);
        when(jwtService.requirePlayerId(any())).thenReturn(1L);
    }

    @Test
    void readRequestsAlwaysPass() {
        assertThat(interceptor.preHandle(request("GET", "/api/world/map"), response, new Object())).isTrue();
        verify(playerService, never()).requireNotInCultivation(anyLong());
    }

    @Test
    void whitelistedWritesPassWithoutCheck() {
        assertThat(interceptor.preHandle(request("POST", "/api/chat/private"), response, new Object())).isTrue();
        assertThat(interceptor.preHandle(request("POST", "/api/cultivation/settle"), response, new Object())).isTrue();
        assertThat(interceptor.preHandle(request("POST", "/api/battle/training/simulate"), response, new Object())).isTrue();
        verify(playerService, never()).requireNotInCultivation(anyLong());
    }

    @Test
    void guardedWriteBlockedWhileCultivating() {
        doThrow(new BusinessException("正在闭关中，请先出关"))
                .when(playerService).requireNotInCultivation(1L);

        assertThatThrownBy(() -> interceptor.preHandle(request("POST", "/api/world/move"), response, new Object()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("正在闭关中，请先出关");
    }

    @Test
    void guardedWritePassesWhenNotCultivating() {
        assertThat(interceptor.preHandle(request("POST", "/api/world/move"), response, new Object())).isTrue();
        verify(playerService).requireNotInCultivation(1L);
    }

    private HttpServletRequest request(String method, String uri) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getMethod()).thenReturn(method);
        when(request.getRequestURI()).thenReturn(uri);
        return request;
    }
}
