package com.castro.castro_modulith.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    /**
     * Makes sure static files are served with a long cache duration
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/vite/assets/**")
                .addResourceLocations("classpath:/static/vite/assets/")
                .setCachePeriod((int) Duration.ofDays(365).toSeconds()
                );
    }
}
