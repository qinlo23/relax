package com.relax.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.relax.user.domain.entity.RoleDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 共享角色 Mapper，登录校验与后台角色管理共用。
 */
@Mapper
public interface RoleMapper extends BaseMapper<RoleDO> {}
