package com.relax.owl.requirement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.relax.owl.requirement.domain.entity.RequirementDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RequirementMapper extends BaseMapper<RequirementDO> {
}
