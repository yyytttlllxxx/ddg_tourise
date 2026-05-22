package com.lvyou.recommend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class StartupReadyLogger {

    private static final Logger log = LoggerFactory.getLogger(StartupReadyLogger.class);

    private final WebServerApplicationContext applicationContext;
    private final Environment environment;

    public StartupReadyLogger(WebServerApplicationContext applicationContext, Environment environment) {
        this.applicationContext = applicationContext;
        this.environment = environment;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        int port = applicationContext.getWebServer().getPort();
        String contextPath = normalizeContextPath(environment.getProperty("server.servlet.context-path"));
        String protocol = isSslEnabled() ? "https" : "http";
        String baseUrl = String.format("%s://localhost:%d%s", protocol, port, contextPath);

        log.info("旅游规划系统后端已启动");
        log.info("本地访问地址：{}", baseUrl);
    }

    private boolean isSslEnabled() {
        return StringUtils.hasText(environment.getProperty("server.ssl.key-store"))
                || StringUtils.hasText(environment.getProperty("server.ssl.certificate"));
    }

    private String normalizeContextPath(String contextPath) {
        if (!StringUtils.hasText(contextPath) || "/".equals(contextPath)) {
            return "";
        }

        String normalized = contextPath.startsWith("/") ? contextPath : "/" + contextPath;
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
