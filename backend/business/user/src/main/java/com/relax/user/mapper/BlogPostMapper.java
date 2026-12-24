package com.relax.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.relax.user.domain.entity.BlogPostDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BlogPostMapper extends BaseMapper<BlogPostDO> {}
