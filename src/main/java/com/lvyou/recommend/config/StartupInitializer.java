package com.lvyou.recommend.config;

import com.lvyou.recommend.common.util.PathUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class StartupInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupInitializer.class);

    private final AppProperties appProperties;

    public StartupInitializer(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Path staticRoot = PathUtils.resolvePath(appProperties.getStaticRoot());
        Files.createDirectories(staticRoot);
        Files.createDirectories(staticRoot.resolve(appProperties.getUploadSubDir()));
        Files.createDirectories(staticRoot.resolve(appProperties.getUploadSubDir()).resolve("avatars"));
        log.info("Static root initialized at {}", staticRoot);
    }
}
