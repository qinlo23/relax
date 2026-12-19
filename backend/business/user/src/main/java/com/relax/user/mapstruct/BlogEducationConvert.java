package com.relax.user.mapstruct;

import org.mapstruct.Mapper;
import com.relax.user.domain.entity.BlogEducationDO;
import com.relax.user.domain.vo.BlogEducationVO;

import java.util.List;

@Mapper(componentModel = "spring")
public interface BlogEducationConvert {

    BlogEducationVO toVO(BlogEducationDO education);

    List<BlogEducationVO> toVOList(List<BlogEducationDO> educations);
}