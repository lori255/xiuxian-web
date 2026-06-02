package com.xiuxian.game.common.web;

import com.xiuxian.game.common.security.AdminAccessInterceptor;
import com.xiuxian.game.common.security.CurrentPlayerIdArgumentResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final CurrentPlayerIdArgumentResolver currentPlayerIdArgumentResolver;
    private final AdminAccessInterceptor adminAccessInterceptor;

    public WebMvcConfig(CurrentPlayerIdArgumentResolver currentPlayerIdArgumentResolver, AdminAccessInterceptor adminAccessInterceptor) {
        this.currentPlayerIdArgumentResolver = currentPlayerIdArgumentResolver;
        this.adminAccessInterceptor = adminAccessInterceptor;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentPlayerIdArgumentResolver);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAccessInterceptor).addPathPatterns("/api/admin/**");
    }
}
