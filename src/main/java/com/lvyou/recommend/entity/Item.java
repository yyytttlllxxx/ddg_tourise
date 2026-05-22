package com.lvyou.recommend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lvyou.recommend.common.util.FormatUtils;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

@TableName("items")
public class Item implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;
    private Integer categoryId;
    private String name;
    private String summary;
    private String detail;
    private String coverImage;
    private String filePath;
    private BigDecimal price;
    private Integer viewCount;
    private Integer likeCount;
    private Integer collectCount;
    private Integer commentCount;
    private BigDecimal avgRating;
    private BigDecimal hotScore;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getCoverImage() {
        return coverImage;
    }

    public void setCoverImage(String coverImage) {
        this.coverImage = coverImage;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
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

    public Integer getCollectCount() {
        return collectCount;
    }

    public void setCollectCount(Integer collectCount) {
        this.collectCount = collectCount;
    }

    public Integer getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(Integer commentCount) {
        this.commentCount = commentCount;
    }

    public BigDecimal getAvgRating() {
        return avgRating;
    }

    public void setAvgRating(BigDecimal avgRating) {
        this.avgRating = avgRating;
    }

    public BigDecimal getHotScore() {
        return hotScore;
    }

    public void setHotScore(BigDecimal hotScore) {
        this.hotScore = hotScore;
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

    public void updateHotScore() {
        double view = viewCount == null ? 0 : viewCount;
        double like = likeCount == null ? 0 : likeCount;
        double collect = collectCount == null ? 0 : collectCount;
        double comment = commentCount == null ? 0 : commentCount;

        double baseScore = view * 0.1 + like * 0.3 + collect * 0.4 + comment * 0.2;
        double decayFactor = 1D;
        if (createdAt != null) {
            long daysOld = ChronoUnit.DAYS.between(createdAt, LocalDateTime.now());
            if (daysOld > 0) {
                decayFactor = 1D / (1D + daysOld * 0.01);
            }
        }
        this.hotScore = BigDecimal.valueOf(baseScore * decayFactor).setScale(2, RoundingMode.HALF_UP);
    }

    public Map<String, Object> toDict(boolean detailMode, String categoryName) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("category_id", categoryId);
        data.put("category_name", categoryName);
        data.put("name", name);
        data.put("summary", summary);
        data.put("detail", detail);
        data.put("cover_image", coverImage);
        data.put("price", FormatUtils.decimalToDouble(price));
        data.put("view_count", viewCount == null ? 0 : viewCount);
        data.put("like_count", likeCount == null ? 0 : likeCount);
        data.put("collect_count", collectCount == null ? 0 : collectCount);
        data.put("comment_count", commentCount == null ? 0 : commentCount);
        data.put("avg_rating", FormatUtils.decimalToDouble(avgRating));
        data.put("hot_score", FormatUtils.decimalToDouble(hotScore));
        data.put("status", status);
        data.put("created_at", FormatUtils.isoDateTime(createdAt));
        if (detailMode) {
            data.put("file_path", filePath);
            data.put("updated_at", FormatUtils.isoDateTime(updatedAt));
        }
        return data;
    }
}
