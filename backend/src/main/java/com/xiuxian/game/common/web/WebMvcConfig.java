package com.xiuxian.game.common.web;

import com.xiuxian.game.common.security.CurrentPlayerIdArgumentResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final CurrentPlayerIdArgumentResolver currentPlayerIdArgumentResolver;

    public WebMvcConfig(CurrentPlayerIdArgumentResolver currentPlayerIdArgumentResolver) {
        this.currentPlayerIdArgumentResolver = currentPlayerIdArgumentResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentPlayerIdArgumentResolver);
    }
}
