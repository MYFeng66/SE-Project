package com.se.project.resaleplatform.config;

import com.se.project.resaleplatform.interceptor.LoginInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置：登录拦截器与静态图片目录映射。
 */
@Configuration
public class MvcConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;
    private final String picBase;

    public MvcConfig(LoginInterceptor loginInterceptor,
                     @Value("${resale.pic-base}") String picBase) {
        this.loginInterceptor = loginInterceptor;
        this.picBase = "file:" + picBase + "/";
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/error");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/images/product/**").addResourceLocations(picBase + "ProductPics/");
        registry.addResourceHandler("/images/avatar/**").addResourceLocations(picBase + "IconPics/");
        registry.addResourceHandler("/images/review/**").addResourceLocations(picBase + "ReviewPics/");
    }
}
