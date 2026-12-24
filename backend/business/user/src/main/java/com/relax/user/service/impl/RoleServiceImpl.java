package com.relax.user.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.relax.common.exception.BizException;
import com.relax.common.result.ResultStatus;
import com.relax.user.domain.dto.*;
import com.relax.user.domain.entity.RoleDO;
import com.relax.user.domain.vo.RoleInfo;
import com.relax.user.mapper.RoleMapper;
import com.relax.user.service.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Transactional(rollbackFor = Exception.class)
public class RoleServiceImpl implements RoleService {
    private final RoleMapper roleMapper;
    private final AuthorizationService authorization;

    public List<RoleInfo> listAll() {
        return roleMapper.selectList(Wrappers.<RoleDO>lambdaQuery().orderByAsc(RoleDO::getId)).stream()
                .map(this::toVO)
                .toList();
    }

    public RoleInfo getById(Long id) {
        return toVO(authorization.requireRole(id));
    }

    public Long create(RoleCreateCommand command) {
        authorization.lock();
        if (command.getRoleCode() == null || !command.getRoleCode().matches("[A-Z][A-Z0-9_]{1,63}"))
            throw new BizException(ResultStatus.PARAMS_INVALID);
        if (java.util.Set.of("SUPER_ADMIN", "ADMIN", "USER").contains(command.getRoleCode()))
            throw new BizException(ResultStatus.PARAMS_INVALID);
        RoleDO role = new RoleDO();
        role.setRoleCode(command.getRoleCode());
        role.setRoleName(command.getRoleName().trim());
        role.setDescription(command.getDescription());
        role.setEnabled(!Boolean.FALSE.equals(command.getEnabled()));
        role.setBuiltIn(false);
        roleMapper.insert(role);
        audit("ROLE_CREATE", role.getId(), null, snapshot(role));
        return role.getId();
    }

    public Boolean update(Long id, RoleUpdateCommand command) {
        authorization.lock();
        RoleDO role = authorization.requireRole(id);
        var before = snapshot(role);
        if (command.getEnabled() != null && !command.getEnabled().equals(role.getEnabled())) {
            checkMutable(role);
            role.setEnabled(command.getEnabled());
            authorization.bumpRole(id);
        }
        if (command.getRoleName() != null && !command.getRoleName().isBlank())
            role.setRoleName(command.getRoleName().trim());
        if (command.getDescription() != null) role.setDescription(command.getDescription());
        boolean updated = roleMapper.updateById(role) > 0;
        if (updated)
            audit(
                    java.util.Objects.equals(before.get("enabled"), role.getEnabled())
                            ? "ROLE_UPDATE"
                            : Boolean.TRUE.equals(role.getEnabled()) ? "ROLE_ENABLE" : "ROLE_DISABLE",
                    id,
                    before,
                    snapshot(role));
        return updated;
    }

    public Boolean deleteById(Long id) {
        authorization.lock();
        RoleDO role = authorization.requireRole(id);
        checkMutable(role);
        authorization.bumpRole(id);
        boolean deleted = roleMapper.deleteById(id) > 0;
        if (deleted) audit("ROLE_DELETE", id, snapshot(role), null);
        return deleted;
    }

    public Boolean updateEnabled(Long id, Boolean enabled) {
        RoleUpdateCommand command = new RoleUpdateCommand();
        command.setEnabled(enabled);
        return update(id, command);
    }

    private java.util.Map<String, Object> snapshot(RoleDO role) {
        var fields = new java.util.LinkedHashMap<String, Object>();
        fields.put("id", role.getId());
        fields.put("roleCode", role.getRoleCode());
        fields.put("roleName", role.getRoleName());
        fields.put("description", role.getDescription());
        fields.put("enabled", role.getEnabled());
        fields.put("builtIn", role.getBuiltIn());
        return fields;
    }

    private void audit(String action, Long id, Object before, Object after) {
        authorization.audit(action, "ROLE", id, before, after);
    }

    private void checkMutable(RoleDO role) {
        if (Boolean.TRUE.equals(role.getBuiltIn())) throw new BizException(ResultStatus.ROLE_IN_USE);
    }

    private RoleInfo toVO(RoleDO role) {
        RoleInfo result = new RoleInfo();
        BeanUtils.copyProperties(role, result);
        result.setPermissionsEditable(AuthorizationService.permissionsEditable(role));
        return result;
    }
}
