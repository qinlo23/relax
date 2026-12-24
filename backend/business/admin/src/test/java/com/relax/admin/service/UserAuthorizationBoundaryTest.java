package com.relax.admin.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.relax.admin.convert.UserAdminConvert;
import com.relax.admin.domain.dto.*;
import com.relax.admin.domain.entity.UserDO;
import com.relax.admin.mapper.UserAdminMapper;
import com.relax.admin.service.impl.UserAdminServiceImpl;
import com.relax.common.exception.BizException;
import com.relax.common.result.ResultStatus;
import com.relax.common.security.TokenRevocationService;
import com.relax.user.mapper.*;
import com.relax.user.service.AuthorizationService;
import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

class UserAuthorizationBoundaryTest {
    UserAdminMapper users;
    AuthorizationService authorization;
    UserAdminServiceImpl service;

    @BeforeEach
    void setup() {
        users = mock(UserAdminMapper.class);
        authorization = mock(AuthorizationService.class);
        service = new UserAdminServiceImpl(
                users,
                authorization,
                mock(UserAdminConvert.class),
                mock(PasswordEncoder.class),
                mock(TokenRevocationService.class));
        var user = new UserDO();
        user.setId(2L);
        user.setStatus((byte) 0);
        when(users.selectById(2L)).thenReturn(user);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(
                        "editor", null, List.of(new SimpleGrantedAuthority("user:update"))));
    }

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void cannotSmuggleStatusChangeThroughProfileEdit() {
        var command = new UserUpdateDTO();
        command.setStatus((byte) 1);
        assertThrows(AccessDeniedException.class, () -> service.update(2L, command));
        verify(authorization, never()).bumpUser(anyLong());
        verify(users, never()).update(any(UserDO.class), any());
    }

    @Test
    void protectsSuperAdminPasswordAndProfile() {
        doThrow(new AccessDeniedException("protected target"))
                .when(authorization)
                .guardAccountMutation(2L);
        assertThrows(AccessDeniedException.class, () -> service.update(2L, new UserUpdateDTO()));
        var password = new UserPasswordResetDTO();
        password.setNewPassword("validPassword123");
        assertThrows(AccessDeniedException.class, () -> service.resetPassword(2L, password));
        verify(users, never()).update(any(UserDO.class), any());
    }

    @Test
    void lastAdministratorCannotBeDeletedOrBanned() {
        doThrow(new BizException(ResultStatus.ROLE_IN_USE)).when(authorization).protectLastSuperAdmin(2L);
        assertThrows(BizException.class, () -> service.deleteById(2L));
        assertThrows(BizException.class, () -> service.updateStatus(2L, (byte) 1));
        verify(users, never()).deleteById(2L);
        verify(authorization, never()).bumpUser(anyLong());
    }

    @Test
    void protectedAccountsCannotBeDeletedDisabledOrHavePasswordReset() {
        doThrow(new AccessDeniedException("管理员账号受保护")).when(authorization).guardAccountMutation(2L);
        assertThrows(AccessDeniedException.class, () -> service.deleteById(2L));
        assertThrows(AccessDeniedException.class, () -> service.updateStatus(2L, (byte) 1));
        var password = new UserPasswordResetDTO();
        password.setNewPassword("validPassword123");
        assertThrows(AccessDeniedException.class, () -> service.resetPassword(2L, password));
        verify(users, never()).deleteById(2L);
        verify(authorization, never()).bumpUser(anyLong());
    }

    @Test
    void ordinaryAdminCannotCreatePrivilegedAccountBySupplyingRoleIds() {
        var command = new UserCreateDTO();
        command.setUsername("new-user");
        command.setEmail("new@example.com");
        command.setPassword("validPassword123");
        command.setRoleIds(List.of(1L));
        assertThrows(AccessDeniedException.class, () -> service.create(command));
        verify(users, never()).insert(any(UserDO.class));
        verify(authorization, never()).replaceRoles(anyLong(), anyList());
    }
}
