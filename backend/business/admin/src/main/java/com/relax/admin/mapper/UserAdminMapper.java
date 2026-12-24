package com.relax.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.relax.admin.domain.entity.UserDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * 用户表 Mapper 接口
 * </p>
 *
 * @author slnt23
 * @since 2026-04-13 23:53:18
 */
@Mapper
public interface UserAdminMapper extends BaseMapper<UserDO> {}
