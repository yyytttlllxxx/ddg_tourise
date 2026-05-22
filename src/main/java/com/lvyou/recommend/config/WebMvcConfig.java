package com.lvyou.recommend.config;

import com.lvyou.recommend.common.util.PathUtils;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AppProperties appProperties;

    public WebMvcConfig(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String corsOrigins = appProperties.getCorsOrigins();
        String[] origins = StringUtils.hasText(corsOrigins)
            ? Arrays.stream(corsOrigins.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toArray(String[]::new)
            : new String[]{"*"};

        if (origins.length == 1 && "*".equals(origins[0])) {
            registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("*")
                .allowedHeaders("*")
                .allowCredentials(false)
                .maxAge(3600);
            return;
        }

        registry.addMapping("/**")
            .allowedOrigins(origins)
            .allowedMethods("*")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String staticLocation = PathUtils.toFileLocation(appProperties.getStaticRoot());
        registry.addResourceHandler("/static/**")
            .addResourceLocations(staticLocation)
            .setCachePeriod(0);
    }
}
