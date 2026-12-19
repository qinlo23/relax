package com.relax.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.relax.user.domain.entity.AuthorizationAuditDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuthorizationAuditMapper extends BaseMapper<AuthorizationAuditDO> { }
