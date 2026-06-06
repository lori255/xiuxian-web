package com.xiuxian.game.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.xiuxian.game.common.web.UnauthorizedException;
import java.lang.reflect.Method;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

class CurrentPlayerIdArgumentResolverTest {

    private JwtService jwtService;
    private CurrentPlayerIdArgumentResolver resolver;
    private MethodParameter currentPlayerParameter;
    private MethodParameter plainLongParameter;

    @BeforeEach
    void setUp() throws Exception {
        jwtService = new JwtService("xiuxian-game", "test-secret-for-current-player-resolver", 120);
        resolver = new CurrentPlayerIdArgumentResolver(jwtService);
        Method method = CurrentPlayerIdArgumentResolverTest.class.getDeclaredMethod("handler", Long.class, Long.class);
        currentPlayerParameter = new MethodParameter(method, 0);
        plainLongParameter = new MethodParameter(method, 1);
    }

    @Test
    void supportsOnlyAnnotatedLongParameter() {
        assertThat(resolver.supportsParameter(currentPlayerParameter)).isTrue();
        assertThat(resolver.supportsParameter(plainLongParameter)).isFalse();
    }

    @Test
    void resolvesPlayerIdFromBearerToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + jwtService.issueToken(123L, "tester"));

        Object resolved = resolver.resolveArgument(currentPlayerParameter, null, new ServletWebRequest(request), null);

        assertThat(resolved).isEqualTo(123L);
    }

    @Test
    void rejectsMissingToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();

        assertThatThrownBy(() -> resolver.resolveArgument(currentPlayerParameter, null, new ServletWebRequest(request), null))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("缺少登录令牌");
    }

    @SuppressWarnings("unused")
    private void handler(@CurrentPlayerId Long currentPlayerId, Long plainPlayerId) {
    }
}
