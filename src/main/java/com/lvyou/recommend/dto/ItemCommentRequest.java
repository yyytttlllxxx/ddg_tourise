package com.lvyou.recommend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ItemCommentRequest {

    private String content;

    @JsonProperty("parent_id")
    private Integer parentId;

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getParentId() {
        return parentId;
    }

    public void setParentId(Integer parentId) {
        this.parentId = parentId;
    }
}
