package com.lvyou.recommend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lvyou.recommend.entity.Comment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
}
