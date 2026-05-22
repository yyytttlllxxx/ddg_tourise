package com.lvyou.recommend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class AdminSystemConfigRequest {

    @JsonProperty("config_key")
    private String configKey;

    @JsonProperty("config_value")
    private String configValue;

    @JsonProperty("config_type")
    private String configType;

    private String description;

    public String getConfigKey() {
        return configKey;
    }

    public void setConfigKey(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigValue() {
        return configValue;
    }

    public void setConfigValue(String configValue) {
        this.configValue = configValue;
    }

    public String getConfigType() {
        return configType;
    }

    public void setConfigType(String configType) {
        this.configType = configType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
