package com.lvyou.recommend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lvyou.recommend.common.util.FormatUtils;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@TableName("forum_posts")
public class ForumPost implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private String title;
    private String content;
    private Integer viewCount;
    private Integer likeCount;
    private Integer replyCount;
    private Integer isTop;
    private Integer isEssence;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    public Integer getReplyCount() {
        return replyCount;
    }

    public void setReplyCount(Integer replyCount) {
        this.replyCount = replyCount;
    }

    public Integer getIsTop() {
        return isTop;
    }

    public void setIsTop(Integer isTop) {
        this.isTop = isTop;
    }

    public Integer getIsEssence() {
        return isEssence;
    }

    public void setIsEssence(Integer isEssence) {
        this.isEssence = isEssence;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Map<String, Object> toDict(boolean detail, Map<String, Object> userData) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("user_id", userId);
        data.put("user", userData);
        data.put("title", title);
        data.put("view_count", viewCount == null ? 0 : viewCount);
        data.put("like_count", likeCount == null ? 0 : likeCount);
        data.put("reply_count", replyCount == null ? 0 : replyCount);
        data.put("is_top", isTop == null ? 0 : isTop);
        data.put("is_essence", isEssence == null ? 0 : isEssence);
        data.put("status", status);
        data.put("created_at", FormatUtils.isoDateTime(createdAt));
        if (detail) {
            data.put("content", content);
            data.put("updated_at", FormatUtils.isoDateTime(updatedAt));
        }
        return data;
    }
}
