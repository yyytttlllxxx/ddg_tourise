package com.lvyou.recommend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ForumReplyCreateRequest {

    private String content;

    @JsonProperty("reply_to_id")
    private Integer replyToId;

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getReplyToId() {
        return replyToId;
    }

    public void setReplyToId(Integer replyToId) {
        this.replyToId = replyToId;
    }
}
