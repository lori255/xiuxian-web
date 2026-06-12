package com.xiuxian.game.common.web;

import com.xiuxian.game.common.security.AdminAccessInterceptor;
import com.xiuxian.game.common.security.CultivationGuardInterceptor;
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
    private final CultivationGuardInterceptor cultivationGuardInterceptor;

    public WebMvcConfig(
            CurrentPlayerIdArgumentResolver currentPlayerIdArgumentResolver,
            AdminAccessInterceptor adminAccessInterceptor,
            CultivationGuardInterceptor cultivationGuardInterceptor
    ) {
        this.currentPlayerIdArgumentResolver = currentPlayerIdArgumentResolver;
        this.adminAccessInterceptor = adminAccessInterceptor;
        this.cultivationGuardInterceptor = cultivationGuardInterceptor;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentPlayerIdArgumentResolver);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAccessInterceptor).addPathPatterns("/api/admin/**", "/api/gm/**");
        registry.addInterceptor(cultivationGuardInterceptor).addPathPatterns("/api/**");
    }
}
