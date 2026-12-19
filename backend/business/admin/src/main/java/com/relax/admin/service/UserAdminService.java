package com.relax.admin.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.relax.admin.domain.dto.UserCreateDTO;
import com.relax.admin.domain.dto.UserPasswordResetDTO;
import com.relax.admin.domain.dto.UserUpdateDTO;
import com.relax.admin.domain.entity.UserDO;
import com.relax.admin.domain.vo.AdminUserVO;
import com.relax.common.result.ResultPage;

/**
 * <p>
 * 用户表 服务类
 * </p>
 *
 * @author slnt23
 * @since 2026-04-13 23:53:18
 */
public interface UserAdminService extends IService<UserDO> {

    ResultPage<AdminUserVO> page(long pageNum, long pageSize, String keyword, Byte status, Long roleId);

    AdminUserVO getById(Long id);

    Long create(UserCreateDTO createDTO);

    Boolean update(Long id, UserUpdateDTO updateDTO);

    Boolean deleteById(Long id);

    Boolean updateStatus(Long id, Byte status);

    void updateRoles(Long id, java.util.List<Long> roleIds);

    Boolean resetPassword(Long id, UserPasswordResetDTO resetDTO);
}
