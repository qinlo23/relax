package com.relax.user.mapstruct;

import com.relax.user.domain.entity.BlogPostDO;
import com.relax.user.domain.vo.BlogPostVO;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BlogPostConvert {

    @Mapping(target = "tags", ignore = true)
    BlogPostVO toVO(BlogPostDO post);

    List<BlogPostVO> toVOList(List<BlogPostDO> posts);
}
