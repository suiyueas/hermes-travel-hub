package com.touristattraction.system.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${storage.local.path:./uploads}")
    private String localPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path basePath = Paths.get(localPath).toAbsolutePath().normalize();
        String absolutePath = basePath.toUri().toString();

        // 图片按 UUID 命名，内容永不覆盖同名 URL，适合长期强缓存。
        // 浏览器缓存命中后无需再走 Vite proxy / nginx / 后端读盘，本地与生产同样生效。
        registry.addResourceHandler("/files/**")
                .addResourceLocations(absolutePath)
                .setCacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic());
    }
}
