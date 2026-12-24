package com.relax.admin.service;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.relax.admin.controller.*;
import com.relax.common.security.*;
import com.relax.common.security.config.*;
import com.relax.common.security.handler.*;
import com.relax.user.service.AuthorizationAuditService;
import com.relax.user.service.AuthorizationService;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

class AuthorizationAuditSecurityTest {
    AnnotationConfigWebApplicationContext context;
    MockMvc mvc;
    AuthorizationProvider authorization;
    AuthorizationAuditService audits;
    JwtTokenProvider tokens;

    @Configuration
    @EnableWebMvc
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import({
        SecurityConfig.class,
        AdminAuthorizationConfig.class,
        SecurityJsonConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
    })
    static class Config {
        @Bean
        AuthorizationService authorization() {
            return mock(AuthorizationService.class);
        }

        @Bean
        TokenRevocationService revocation() {
            return mock(TokenRevocationService.class);
        }

        @Bean
        JwtTokenProvider tokens() {
            return new JwtTokenProvider("audit-test-key-with-at-least-32-bytes", 60000);
        }

        @Bean
        AuthorizationAuditService audits() {
            return mock(AuthorizationAuditService.class);
        }

        @Bean
        RoleAdminService roles() {
            return mock(RoleAdminService.class);
        }

        @Bean
        UserAdminService users() {
            return mock(UserAdminService.class);
        }

        @Bean
        AuthorizationAuditController auditController(AuthorizationAuditService audits) {
            return new AuthorizationAuditController(audits);
        }

        @Bean
        RoleAdminController rolesController(RoleAdminService roles, AuthorizationService authorization) {
            return new RoleAdminController(roles, authorization);
        }

        @Bean
        UserAdminController usersController(UserAdminService users) {
            return new UserAdminController(users);
        }
    }

    @BeforeEach
    void setup() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(Config.class);
        context.refresh();
        authorization = org.springframework.test.util.AopTestUtils.getUltimateTargetObject(
                context.getBean(AuthorizationProvider.class));
        tokens = context.getBean(JwtTokenProvider.class);
        audits = org.springframework.test.util.AopTestUtils.getUltimateTargetObject(
                context.getBean(AuthorizationAuditService.class));
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean(FilterChainProxy.class))
                .build();
    }

    @AfterEach
    void cleanup() {
        context.close();
    }

    String token(String role) {
        when(authorization.load(3L))
                .thenReturn(new AuthorizationProvider.Authorization(
                        0,
                        true,
                        List.of(role),
                        List.of("admin:access", "user:read", "role:manage", "authorization-audit:read")));
        return "Bearer " + tokens.generateToken(3L, "test", "test@example.com", role, 0, 0);
    }

    @Test
    void anonymousCannotReadAuthorizationAudit() throws Exception {
        mvc.perform(get("/api/admin/authorization-audits")).andExpect(status().isUnauthorized());
        verifyNoInteractions(audits);
    }

    @Test
    void ordinaryAndCustomAdminsCannotDelegateEvenWithForgedReservedPermissions() throws Exception {
        for (String role : List.of("ADMIN", "EDITOR")) {
            String token = token(role);
            mvc.perform(get("/api/admin/authorization-audits").header("Authorization", token))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/admin/role-do").header("Authorization", token))
                    .andExpect(status().isForbidden());
            mvc.perform(put("/api/admin/user-do/2/roles")
                            .header("Authorization", token)
                            .contentType("application/json")
                            .content("{\"roleIds\":[1]}"))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(audits, context.getBean(RoleAdminService.class), context.getBean(UserAdminService.class));
    }

    @Test
    void superAdministratorCanQueryAuditButNoAuditWriteEndpointExists() throws Exception {
        String token = token("SUPER_ADMIN");
        when(audits.page(any())).thenReturn(new Page<>(1, 20));
        mvc.perform(get("/api/admin/authorization-audits").header("Authorization", token))
                .andExpect(status().isOk());
        mvc.perform(post("/api/admin/authorization-audits")
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void changedAuthorizationVersionImmediatelyRejectsOldSession() throws Exception {
        String token = token("ADMIN");
        when(authorization.load(3L))
                .thenReturn(
                        new AuthorizationProvider.Authorization(1, true, List.of("ADMIN"), List.of("admin:access")));
        mvc.perform(get("/api/admin/user-do").header("Authorization", token)).andExpect(status().isUnauthorized());
    }
}
