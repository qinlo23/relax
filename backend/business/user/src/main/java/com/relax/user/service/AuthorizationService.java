package com.relax.user.service;

import com.relax.common.exception.BizException;
import com.relax.common.log.annotation.OperationLog;
import com.relax.common.log.constant.LogType;
import com.relax.common.result.ResultStatus;
import com.relax.common.security.AuthorizationProvider;
import com.relax.user.domain.entity.RoleDO;
import com.relax.user.domain.vo.PermissionInfo;
import com.relax.user.mapper.AuthorizationMapper;
import com.relax.user.mapper.RoleMapper;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthorizationService implements AuthorizationProvider {
    private final AuthorizationMapper mapper;
    private final RoleMapper roleMapper;
    private final AuthorizationAuditService audits;

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Authorization load(Long userId) {
        if (userId == null) return null;
        var user = mapper.account(userId);
        if (user == null) return null;
        var roles = mapper.roles(userId).stream()
                .filter(r -> Boolean.TRUE.equals(r.getEnabled()))
                .map(RoleDO::getRoleCode)
                .toList();
        var permissions = roles.contains("SUPER_ADMIN")
                ? mapper.catalog().stream().map(PermissionInfo::getCode).toList()
                : mapper.permissions(userId).stream()
                        .filter(code -> !reservedPermission(code))
                        .toList();
        return new Authorization(user.getAuthVersion(), Objects.equals(user.getStatus(), 0), roles, permissions);
    }

    public List<RoleDO> roles(Long userId) {
        return mapper.roles(userId);
    }

    public List<PermissionInfo> catalog() {
        return mapper.catalog();
    }

    public List<String> rolePermissions(Long id) {
        requireRole(id);
        return mapper.rolePermissions(id);
    }

    public RoleDO requireRole(Long id) {
        var role = roleMapper.selectById(id);
        if (role == null) throw new BizException(ResultStatus.NOT_FOUND);
        return role;
    }

    public void lock() {
        if (mapper.lockAdministration() == null) throw new IllegalStateException("SUPER_ADMIN role missing");
    }
    /** Caller must hold the administration lock in the surrounding transaction. */
    public void protectLastSuperAdmin(Long id) {
        var user = mapper.account(id);
        if (user == null) throw new BizException(ResultStatus.NOT_FOUND);
        if (Objects.equals(user.getStatus(), 0)
                && mapper.roles(id).stream().anyMatch(r -> "SUPER_ADMIN".equals(r.getRoleCode()))
                && mapper.activeSuperAdmins() <= 1) {
            throw new BizException(ResultStatus.ROLE_IN_USE);
        }
    }
    /** Prevent credential/status/profile operations from becoming an indirect super-admin grant. */
    public void guardAccountMutation(Long id) {
        boolean superAdmin = com.relax.common.security.PermissionChecks.has("ROLE_SUPER_ADMIN");
        if (!superAdmin && isProtectedAccount(id))
            throw new org.springframework.security.access.AccessDeniedException("普通管理员只能管理普通用户账号");
    }

    public boolean isProtectedAccount(Long id) {
        return mapper.protectedAccount(id) > 0;
    }

    public boolean canManageAccount(Long id) {
        return com.relax.common.security.PermissionChecks.has("ROLE_SUPER_ADMIN") || !isProtectedAccount(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void initializeDefaultRole(Long userId) {
        lock();
        if (mapper.account(userId) == null || !mapper.roles(userId).isEmpty())
            throw new BizException(ResultStatus.PARAMS_INVALID);
        var role = roleMapper.selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.<RoleDO>lambdaQuery()
                .eq(RoleDO::getRoleCode, "USER")
                .eq(RoleDO::getEnabled, true));
        if (role == null) throw new BizException(ResultStatus.ROLE_FAILED);
        mapper.assign(userId, role.getId());
        audit("USER_ROLES", "USER", userId, List.of(), List.of(role.getId()));
    }

    public void bumpUser(Long id) {
        mapper.bumpUser(id);
    }

    public void bumpRole(Long id) {
        mapper.bumpRole(id);
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional(rollbackFor = Exception.class)
    @OperationLog(type = LogType.ADMIN, module = "授权管理", action = "分配用户角色")
    public void replaceRoles(Long userId, List<Long> roleIds) {
        lock();
        if (mapper.account(userId) == null) throw new BizException(ResultStatus.NOT_FOUND);
        if (roleIds == null || roleIds.isEmpty() || roleIds.stream().anyMatch(Objects::isNull))
            throw new BizException(ResultStatus.PARAMS_INVALID);
        var ids = new TreeSet<>(roleIds);
        var selected = ids.stream().map(this::requireRole).toList();
        if (selected.stream().anyMatch(r -> !Boolean.TRUE.equals(r.getEnabled())))
            throw new BizException(ResultStatus.ROLE_FAILED);
        if (selected.stream().noneMatch(r -> "SUPER_ADMIN".equals(r.getRoleCode()))) protectLastSuperAdmin(userId);
        var before = mapper.roles(userId).stream().map(RoleDO::getId).toList();
        if (new TreeSet<>(before).equals(ids)) return;
        mapper.clearRoles(userId);
        ids.forEach(id -> mapper.assign(userId, id));
        mapper.bumpUser(userId);
        audit("USER_ROLES", "USER", userId, before, ids);
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional(rollbackFor = Exception.class)
    @OperationLog(type = LogType.ADMIN, module = "授权管理", action = "配置角色权限")
    public void replacePermissions(Long roleId, List<String> codes) {
        lock();
        var role = requireRole(roleId);
        if (!permissionsEditable(role) || codes == null || codes.stream().anyMatch(Objects::isNull))
            throw new BizException(ResultStatus.PARAMS_INVALID);
        var selected = new TreeSet<>(codes);
        var known = mapper.catalog().stream().map(PermissionInfo::getCode).collect(java.util.stream.Collectors.toSet());
        if (!known.containsAll(selected) || selected.stream().anyMatch(AuthorizationService::reservedPermission))
            throw new BizException(ResultStatus.PARAMS_INVALID);
        // An operation requires its corresponding page; all admin permissions require entry access.
        for (String code : List.copyOf(selected)) {
            String read = code.substring(0, code.indexOf(':')) + ":read";
            if (known.contains(read)) selected.add(read);
        }
        if (!selected.isEmpty()) selected.add("admin:access");
        var before = mapper.rolePermissions(roleId);
        if (new TreeSet<>(before).equals(selected)) return;
        mapper.clearPermissions(roleId);
        selected.forEach(code -> mapper.grant(roleId, code));
        mapper.bumpRole(roleId);
        audit("ROLE_PERMISSIONS", "ROLE", roleId, before, selected);
    }

    public static boolean permissionsEditable(RoleDO role) {
        return !java.util.Set.of("SUPER_ADMIN", "USER").contains(role.getRoleCode())
                && (!Boolean.TRUE.equals(role.getBuiltIn()) || "ADMIN".equals(role.getRoleCode()));
    }

    private static boolean reservedPermission(String code) {
        return code.startsWith("role:") || code.startsWith("authorization:") || code.startsWith("authorization-audit:");
    }

    public void audit(String action, String targetType, Long id, Object before, Object after) {
        audits.record(action, targetType, id, before, after);
    }
}
