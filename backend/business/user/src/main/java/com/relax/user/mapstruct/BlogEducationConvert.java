package com.relax.user.mapstruct;

import com.relax.user.domain.entity.BlogEducationDO;
import com.relax.user.domain.vo.BlogEducationVO;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BlogEducationConvert {

    BlogEducationVO toVO(BlogEducationDO education);

    List<BlogEducationVO> toVOList(List<BlogEducationDO> educations);
}
