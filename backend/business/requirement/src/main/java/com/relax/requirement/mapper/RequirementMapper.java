package com.relax.requirement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.relax.requirement.domain.entity.RequirementDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RequirementMapper extends BaseMapper<RequirementDO> {
}
