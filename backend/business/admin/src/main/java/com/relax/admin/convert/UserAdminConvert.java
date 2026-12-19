package com.relax.admin.convert;


import org.mapstruct.Mapper;
import com.relax.admin.domain.entity.UserDO;
import com.relax.admin.domain.vo.AdminUserVO;

import java.util.List;

/**
 * 后台用户管理 MapStruct
 *
 * @author slnt23
 * @since 2026/8/14
 */
@Mapper(componentModel = "spring")
public interface UserAdminConvert {

    @org.mapstruct.Mapping(target = "roles", ignore = true)
    @org.mapstruct.Mapping(target = "manageable", ignore = true)
    AdminUserVO toVO(UserDO userDO);

    List<AdminUserVO> toVO(List<UserDO> userDOS);
}
