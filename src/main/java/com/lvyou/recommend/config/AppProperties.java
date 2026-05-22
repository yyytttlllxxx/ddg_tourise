package com.lvyou.recommend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Ai ai = new Ai();
    private String corsOrigins = "*";
    private String staticRoot = "./static";
    private String uploadSubDir = "uploads";
    private String avatarDefault = "/static/avatar.png";

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public Ai getAi() {
        return ai;
    }

    public void setAi(Ai ai) {
        this.ai = ai;
    }

    public String getCorsOrigins() {
        return corsOrigins;
    }

    public void setCorsOrigins(String corsOrigins) {
        this.corsOrigins = corsOrigins;
    }

    public String getStaticRoot() {
        return staticRoot;
    }

    public void setStaticRoot(String staticRoot) {
        this.staticRoot = staticRoot;
    }

    public String getUploadSubDir() {
        return uploadSubDir;
    }

    public void setUploadSubDir(String uploadSubDir) {
        this.uploadSubDir = uploadSubDir;
    }

    public String getAvatarDefault() {
        return avatarDefault;
    }

    public void setAvatarDefault(String avatarDefault) {
        this.avatarDefault = avatarDefault;
    }

    public static class Jwt {

        private String secret;
        private long accessTokenExpires = 86400L;
        private long refreshTokenExpires = 2592000L;
        private String headerName = "Authorization";
        private String headerPrefix = "Bearer";

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getAccessTokenExpires() {
            return accessTokenExpires;
        }

        public void setAccessTokenExpires(long accessTokenExpires) {
            this.accessTokenExpires = accessTokenExpires;
        }

        public long getRefreshTokenExpires() {
            return refreshTokenExpires;
        }

        public void setRefreshTokenExpires(long refreshTokenExpires) {
            this.refreshTokenExpires = refreshTokenExpires;
        }

        public String getHeaderName() {
            return headerName;
        }

        public void setHeaderName(String headerName) {
            this.headerName = headerName;
        }

        public String getHeaderPrefix() {
            return headerPrefix;
        }

        public void setHeaderPrefix(String headerPrefix) {
            this.headerPrefix = headerPrefix;
        }
    }

    public static class Ai {

        private String apiKey;
        private String baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1";
        private String model = "qwen-turbo";
        private int maxTokens = 1800;
        private double temperature = 0.7D;
        private boolean enableSearch = true;

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public int getMaxTokens() {
            return maxTokens;
        }

        public void setMaxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
        }

        public double getTemperature() {
            return temperature;
        }

        public void setTemperature(double temperature) {
            this.temperature = temperature;
        }

        public boolean isEnableSearch() {
            return enableSearch;
        }

        public void setEnableSearch(boolean enableSearch) {
            this.enableSearch = enableSearch;
        }
    }
}
