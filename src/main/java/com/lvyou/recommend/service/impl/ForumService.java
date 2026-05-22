package com.lvyou.recommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lvyou.recommend.common.exception.ApiException;
import com.lvyou.recommend.dto.ForumPostCreateRequest;
import com.lvyou.recommend.dto.ForumReplyCreateRequest;
import com.lvyou.recommend.entity.ForumPost;
import com.lvyou.recommend.entity.ForumPostLike;
import com.lvyou.recommend.entity.ForumReply;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.mapper.ForumPostLikeMapper;
import com.lvyou.recommend.mapper.ForumPostMapper;
import com.lvyou.recommend.mapper.ForumReplyMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ForumService {

    private final ForumPostMapper forumPostMapper;
    private final ForumReplyMapper forumReplyMapper;
    private final ForumPostLikeMapper forumPostLikeMapper;
    private final CommonLookupService commonLookupService;

    public ForumService(ForumPostMapper forumPostMapper,
                        ForumReplyMapper forumReplyMapper,
                        ForumPostLikeMapper forumPostLikeMapper,
                        CommonLookupService commonLookupService) {
        this.forumPostMapper = forumPostMapper;
        this.forumReplyMapper = forumReplyMapper;
        this.forumPostLikeMapper = forumPostLikeMapper;
        this.commonLookupService = commonLookupService;
    }

    public Map<String, Object> getPosts(int page, int perPage, String sort, Integer optionalUserId) {
        LambdaQueryWrapper<ForumPost> wrapper = new LambdaQueryWrapper<ForumPost>().eq(ForumPost::getStatus, 1);

        if ("hot".equals(sort)) {
            wrapper.orderByDesc(ForumPost::getLikeCount);
        } else if ("replies".equals(sort)) {
            wrapper.orderByDesc(ForumPost::getReplyCount);
        } else {
            wrapper.orderByDesc(ForumPost::getCreatedAt);
        }
        wrapper.orderByDesc(ForumPost::getIsTop);

        Page<ForumPost> resultPage = forumPostMapper.selectPage(new Page<>(page, perPage), wrapper);
        List<ForumPost> posts = resultPage.getRecords();

        Set<Integer> userIds = posts.stream().map(ForumPost::getUserId).collect(Collectors.toSet());
        Map<Integer, Map<String, Object>> userMap = commonLookupService.userDictMap(userIds, false);

        Set<Integer> likedPostIds = new HashSet<>();
        if (optionalUserId != null && !posts.isEmpty()) {
            Set<Integer> postIds = posts.stream().map(ForumPost::getId).collect(Collectors.toSet());
            List<ForumPostLike> likes = forumPostLikeMapper.selectList(new LambdaQueryWrapper<ForumPostLike>()
                .eq(ForumPostLike::getUserId, optionalUserId)
                .in(ForumPostLike::getPostId, postIds));
            likedPostIds = likes.stream()
                .map(ForumPostLike::getPostId)
                .collect(Collectors.toSet());
        }

        List<Map<String, Object>> postItems = new ArrayList<>();
        for (ForumPost post : posts) {
            Map<String, Object> data = post.toDict(false, userMap.get(post.getUserId()));
            data.put("is_liked", likedPostIds.contains(post.getId()));
            postItems.add(data);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("posts", postItems);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        response.put("pages", resultPage.getPages());
        return response;
    }

    @Transactional
    public Map<String, Object> createPost(User user, ForumPostCreateRequest request) {
        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        String content = request.getContent() == null ? "" : request.getContent().trim();

        if (!StringUtils.hasText(title) || !StringUtils.hasText(content)) {
            throw new ApiException(400, "标题和内容不能为空");
        }

        if (title.length() > 200) {
            throw new ApiException(400, "标题长度不能超过200字符");
        }

        LocalDateTime now = LocalDateTime.now();
        ForumPost post = new ForumPost();
        post.setUserId(user.getId());
        post.setTitle(title);
        post.setContent(content);
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setReplyCount(0);
        post.setIsTop(0);
        post.setIsEssence(0);
        post.setStatus(1);
        post.setCreatedAt(now);
        post.setUpdatedAt(now);
        forumPostMapper.insert(post);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "发布成功");
        response.put("post", post.toDict(true, commonLookupService.userDict(user.getId(), false)));
        return response;
    }

    @Transactional
    public Map<String, Object> getPostDetail(int postId, Integer optionalUserId) {
        ForumPost post = forumPostMapper.selectOne(new LambdaQueryWrapper<ForumPost>()
            .eq(ForumPost::getId, postId)
            .eq(ForumPost::getStatus, 1)
            .last("LIMIT 1"));

        if (post == null) {
            throw new ApiException(404, "帖子不存在");
        }

        post.setViewCount((post.getViewCount() == null ? 0 : post.getViewCount()) + 1);
        post.setUpdatedAt(LocalDateTime.now());
        forumPostMapper.updateById(post);

        boolean isLiked = false;
        if (optionalUserId != null) {
            isLiked = forumPostLikeMapper.selectCount(new LambdaQueryWrapper<ForumPostLike>()
                .eq(ForumPostLike::getUserId, optionalUserId)
                .eq(ForumPostLike::getPostId, postId)) > 0;
        }

        Map<String, Object> response = post.toDict(true, commonLookupService.userDict(post.getUserId(), false));
        response.put("is_liked", isLiked);
        return response;
    }

    @Transactional
    public Map<String, Object> updatePost(int postId, User user, ForumPostCreateRequest request) {
        ForumPost post = forumPostMapper.selectById(postId);
        if (post == null) {
            throw new ApiException(404, "帖子不存在");
        }

        if (!post.getUserId().equals(user.getId()) && !"admin".equals(user.getRole())) {
            throw new ApiException(403, "无权限修改此帖子");
        }

        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        String content = request.getContent() == null ? "" : request.getContent().trim();

        if (StringUtils.hasText(title)) {
            post.setTitle(title);
        }
        if (StringUtils.hasText(content)) {
            post.setContent(content);
        }

        post.setUpdatedAt(LocalDateTime.now());
        forumPostMapper.updateById(post);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "更新成功");
        response.put("post", post.toDict(true, commonLookupService.userDict(post.getUserId(), false)));
        return response;
    }

    @Transactional
    public Map<String, Object> deletePost(int postId, User user) {
        ForumPost post = forumPostMapper.selectById(postId);
        if (post == null) {
            throw new ApiException(404, "帖子不存在");
        }

        if (!post.getUserId().equals(user.getId()) && !"admin".equals(user.getRole())) {
            throw new ApiException(403, "无权限删除此帖子");
        }

        post.setStatus(0);
        post.setUpdatedAt(LocalDateTime.now());
        forumPostMapper.updateById(post);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "删除成功");
        return response;
    }

    public Map<String, Object> getReplies(int postId, int page, int perPage) {
        ForumPost post = forumPostMapper.selectOne(new LambdaQueryWrapper<ForumPost>()
            .eq(ForumPost::getId, postId)
            .eq(ForumPost::getStatus, 1)
            .last("LIMIT 1"));

        if (post == null) {
            throw new ApiException(404, "帖子不存在");
        }

        Page<ForumReply> resultPage = forumReplyMapper.selectPage(new Page<>(page, perPage),
            new LambdaQueryWrapper<ForumReply>()
                .eq(ForumReply::getPostId, postId)
                .eq(ForumReply::getStatus, 1)
                .orderByAsc(ForumReply::getCreatedAt));

        List<ForumReply> replies = resultPage.getRecords();
        Set<Integer> userIds = replies.stream().map(ForumReply::getUserId).collect(Collectors.toSet());

        Set<Integer> replyToIds = replies.stream()
            .map(ForumReply::getReplyToId)
            .filter(id -> id != null)
            .collect(Collectors.toSet());

        Map<Integer, ForumReply> replyToMap = replyToIds.isEmpty()
            ? Map.of()
            : forumReplyMapper.selectList(new LambdaQueryWrapper<ForumReply>().in(ForumReply::getId, replyToIds))
                .stream()
                .collect(Collectors.toMap(ForumReply::getId, r -> r, (a, b) -> a));

        replyToMap.values().forEach(reply -> userIds.add(reply.getUserId()));

        Map<Integer, Map<String, Object>> userMap = commonLookupService.userDictMap(userIds, false);

        List<Map<String, Object>> replyItems = new ArrayList<>();
        for (ForumReply reply : replies) {
            Map<String, Object> replyToUser = null;
            if (reply.getReplyToId() != null) {
                ForumReply targetReply = replyToMap.get(reply.getReplyToId());
                if (targetReply != null) {
                    replyToUser = userMap.get(targetReply.getUserId());
                }
            }
            replyItems.add(reply.toDict(userMap.get(reply.getUserId()), replyToUser));
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("replies", replyItems);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        response.put("pages", resultPage.getPages());
        return response;
    }

    @Transactional
    public Map<String, Object> createReply(int postId, User user, ForumReplyCreateRequest request) {
        ForumPost post = forumPostMapper.selectOne(new LambdaQueryWrapper<ForumPost>()
            .eq(ForumPost::getId, postId)
            .eq(ForumPost::getStatus, 1)
            .last("LIMIT 1"));
        if (post == null) {
            throw new ApiException(404, "帖子不存在");
        }

        String content = request.getContent() == null ? "" : request.getContent().trim();
        Integer replyToId = request.getReplyToId();

        if (!StringUtils.hasText(content)) {
            throw new ApiException(400, "回复内容不能为空");
        }

        ForumReply replyTo = null;
        if (replyToId != null) {
            replyTo = forumReplyMapper.selectById(replyToId);
            if (replyTo == null || !postIdEquals(replyTo.getPostId(), postId)) {
                throw new ApiException(404, "回复目标不存在");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        ForumReply reply = new ForumReply();
        reply.setPostId(postId);
        reply.setUserId(user.getId());
        reply.setContent(content);
        reply.setReplyToId(replyToId);
        reply.setLikeCount(0);
        reply.setStatus(1);
        reply.setCreatedAt(now);
        reply.setUpdatedAt(now);
        forumReplyMapper.insert(reply);

        post.setReplyCount((post.getReplyCount() == null ? 0 : post.getReplyCount()) + 1);
        post.setUpdatedAt(now);
        forumPostMapper.updateById(post);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "回复成功");
        response.put("reply", reply.toDict(
            commonLookupService.userDict(user.getId(), false),
            replyTo == null ? null : commonLookupService.userDict(replyTo.getUserId(), false)
        ));
        return response;
    }

    @Transactional
    public Map<String, Object> likePost(int postId, User user) {
        ForumPost post = forumPostMapper.selectOne(new LambdaQueryWrapper<ForumPost>()
            .eq(ForumPost::getId, postId)
            .eq(ForumPost::getStatus, 1)
            .last("LIMIT 1"));
        if (post == null) {
            throw new ApiException(404, "帖子不存在");
        }

        ForumPostLike existing = forumPostLikeMapper.selectOne(new LambdaQueryWrapper<ForumPostLike>()
            .eq(ForumPostLike::getUserId, user.getId())
            .eq(ForumPostLike::getPostId, postId)
            .last("LIMIT 1"));
        if (existing != null) {
            throw new ApiException(400, "已经点赞过了");
        }

        ForumPostLike like = new ForumPostLike();
        like.setUserId(user.getId());
        like.setPostId(postId);
        like.setCreatedAt(LocalDateTime.now());
        forumPostLikeMapper.insert(like);

        post.setLikeCount((post.getLikeCount() == null ? 0 : post.getLikeCount()) + 1);
        post.setUpdatedAt(LocalDateTime.now());
        forumPostMapper.updateById(post);

        return message("点赞成功");
    }

    @Transactional
    public Map<String, Object> unlikePost(int postId, User user) {
        ForumPost post = forumPostMapper.selectOne(new LambdaQueryWrapper<ForumPost>()
            .eq(ForumPost::getId, postId)
            .eq(ForumPost::getStatus, 1)
            .last("LIMIT 1"));
        if (post == null) {
            throw new ApiException(404, "帖子不存在");
        }

        ForumPostLike like = forumPostLikeMapper.selectOne(new LambdaQueryWrapper<ForumPostLike>()
            .eq(ForumPostLike::getUserId, user.getId())
            .eq(ForumPostLike::getPostId, postId)
            .last("LIMIT 1"));
        if (like == null) {
            throw new ApiException(400, "未点赞过");
        }

        forumPostLikeMapper.deleteById(like.getId());

        post.setLikeCount(Math.max(0, (post.getLikeCount() == null ? 0 : post.getLikeCount()) - 1));
        post.setUpdatedAt(LocalDateTime.now());
        forumPostMapper.updateById(post);
        return message("取消点赞成功");
    }

    @Transactional
    public Map<String, Object> likeReply(int replyId, User user) {
        ForumReply reply = forumReplyMapper.selectOne(new LambdaQueryWrapper<ForumReply>()
            .eq(ForumReply::getId, replyId)
            .eq(ForumReply::getStatus, 1)
            .last("LIMIT 1"));
        if (reply == null) {
            throw new ApiException(404, "回复不存在");
        }

        ForumPost post = forumPostMapper.selectOne(new LambdaQueryWrapper<ForumPost>()
            .eq(ForumPost::getId, reply.getPostId())
            .eq(ForumPost::getStatus, 1)
            .last("LIMIT 1"));
        if (post == null) {
            throw new ApiException(404, "回复不存在");
        }

        ForumPostLike existing = forumPostLikeMapper.selectOne(new LambdaQueryWrapper<ForumPostLike>()
            .eq(ForumPostLike::getUserId, user.getId())
            .eq(ForumPostLike::getReplyId, replyId)
            .last("LIMIT 1"));
        if (existing != null) {
            throw new ApiException(400, "已经点赞过了");
        }

        ForumPostLike like = new ForumPostLike();
        like.setUserId(user.getId());
        like.setReplyId(replyId);
        like.setCreatedAt(LocalDateTime.now());
        forumPostLikeMapper.insert(like);

        reply.setLikeCount((reply.getLikeCount() == null ? 0 : reply.getLikeCount()) + 1);
        reply.setUpdatedAt(LocalDateTime.now());
        forumReplyMapper.updateById(reply);

        return message("点赞成功");
    }

    public Map<String, Object> myPosts(User user, int page, int perPage) {
        Page<ForumPost> resultPage = forumPostMapper.selectPage(new Page<>(page, perPage),
            new LambdaQueryWrapper<ForumPost>()
                .eq(ForumPost::getUserId, user.getId())
                .eq(ForumPost::getStatus, 1)
                .orderByDesc(ForumPost::getCreatedAt));

        Map<String, Object> currentUser = commonLookupService.userDict(user.getId(), false);
        List<Map<String, Object>> posts = resultPage.getRecords().stream()
            .map(post -> post.toDict(false, currentUser))
            .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("posts", posts);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        response.put("pages", resultPage.getPages());
        return response;
    }

    private Map<String, Object> message(String message) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("message", message);
        return data;
    }

    private boolean postIdEquals(Integer left, int right) {
        return left != null && left == right;
    }
}
