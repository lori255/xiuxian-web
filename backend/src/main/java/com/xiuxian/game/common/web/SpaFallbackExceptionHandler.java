package com.xiuxian.game.common.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SpaFallbackExceptionHandler {

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNoResource(NoResourceFoundException exception, HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (isSpaRoute(request.getMethod(), path)) {
            return new ModelAndView("forward:/index.html");
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.fail("资源不存在", "RESOURCE_NOT_FOUND"));
    }

    static boolean isSpaRoute(String method, String path) {
        if (!HttpMethod.GET.matches(method)) {
            return false;
        }
        if (path == null || path.isBlank() || "/".equals(path)) {
            return true;
        }
        if (path.startsWith("/api/") || "/api".equals(path)
                || path.startsWith("/ws/") || "/ws".equals(path)
                || path.startsWith("/ws-native/") || "/ws-native".equals(path)
                || path.startsWith("/actuator/") || "/actuator".equals(path)
                || "/error".equals(path)) {
            return false;
        }
        String lastSegment = path.substring(path.lastIndexOf('/') + 1);
        return !lastSegment.contains(".");
    }
}
