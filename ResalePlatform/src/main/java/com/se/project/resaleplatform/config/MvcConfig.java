package com.se.project.resaleplatform.config;

import com.se.project.resaleplatform.interceptor.LoginInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MvcConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;

    private static final String BASE = "file:D:/Study/Projects/SEProject/ResalePlatform/Pics/";

    public MvcConfig(LoginInterceptor loginInterceptor) {
        this.loginInterceptor = loginInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/error");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/images/product/**").addResourceLocations(BASE + "ProductPics/");
        registry.addResourceHandler("/images/avatar/**").addResourceLocations(BASE + "IconPics/");
        registry.addResourceHandler("/images/review/**").addResourceLocations(BASE + "ReviewPics/");
    }
}
