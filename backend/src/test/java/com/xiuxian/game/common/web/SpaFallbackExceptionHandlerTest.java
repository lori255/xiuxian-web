package com.xiuxian.game.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class SpaFallbackExceptionHandlerTest {

    private final SpaFallbackExceptionHandler handler = new SpaFallbackExceptionHandler();

    @Test
    void frontendRoutesWithoutFileExtensionsUseSpaFallback() {
        assertThat(SpaFallbackExceptionHandler.isSpaRoute("GET", "/merchant")).isTrue();
        assertThat(SpaFallbackExceptionHandler.isSpaRoute("GET", "/future/page")).isTrue();
        assertThat(SpaFallbackExceptionHandler.isSpaRoute("GET", "/guide/details")).isTrue();
    }

    @Test
    void backendAndAssetRoutesDoNotUseSpaFallback() {
        assertThat(SpaFallbackExceptionHandler.isSpaRoute("GET", "/api/merchant/offers")).isFalse();
        assertThat(SpaFallbackExceptionHandler.isSpaRoute("GET", "/ws/info")).isFalse();
        assertThat(SpaFallbackExceptionHandler.isSpaRoute("GET", "/ws-native")).isFalse();
        assertThat(SpaFallbackExceptionHandler.isSpaRoute("GET", "/assets/index.js")).isFalse();
        assertThat(SpaFallbackExceptionHandler.isSpaRoute("GET", "/favicon.ico")).isFalse();
        assertThat(SpaFallbackExceptionHandler.isSpaRoute("POST", "/merchant")).isFalse();
    }

    @Test
    void missingFrontendRouteForwardsToIndex() {
        Object response = handler.handleNoResource(
                new NoResourceFoundException(HttpMethod.GET, "/merchant"),
                request("GET", "/merchant")
        );

        assertThat(response).isInstanceOf(ModelAndView.class);
        assertThat(((ModelAndView) response).getViewName()).isEqualTo("forward:/index.html");
    }

    @Test
    void missingApiRouteKeepsJsonNotFound() {
        Object response = handler.handleNoResource(
                new NoResourceFoundException(HttpMethod.GET, "/api/missing"),
                request("GET", "/api/missing")
        );

        assertThat(response).isInstanceOf(ResponseEntity.class);
        ResponseEntity<?> entity = (ResponseEntity<?>) response;
        assertThat(entity.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(entity.getBody()).isEqualTo(ApiResponse.fail("资源不存在", "RESOURCE_NOT_FOUND"));
    }

    private MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRequestURI(path);
        return request;
    }
}
