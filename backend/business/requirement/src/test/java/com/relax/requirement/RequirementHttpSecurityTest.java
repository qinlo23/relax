package com.relax.requirement;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.relax.common.security.*;
import com.relax.common.security.config.*;
import com.relax.common.security.handler.*;
import com.relax.requirement.controller.*;
import com.relax.requirement.service.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/** 使用真实认证过滤链验证前后台端点边界及错误响应。 */
class RequirementHttpSecurityTest {
    AnnotationConfigWebApplicationContext context;
    MockMvc mvc;
    AuthorizationProvider authorization;
    RequirementService service;
    JwtTokenProvider tokens;

    @Configuration
    @EnableWebMvc
    @Import({
        SecurityConfig.class,
        AdminAuthorizationConfig.class,
        SecurityJsonConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        RequirementExceptionHandler.class
    })
    static class Config {
        @Bean
        AuthorizationProvider authorization() {
            return mock(AuthorizationProvider.class);
        }

        @Bean
        TokenRevocationService revocation() {
            return mock(TokenRevocationService.class);
        }

        @Bean
        JwtTokenProvider tokens() {
            return new JwtTokenProvider("requirement-test-key-with-at-least-32-bytes", 60000);
        }

        @Bean
        RequirementService service() {
            return mock(RequirementService.class);
        }

        @Bean
        RequirementAttachmentService files() {
            return mock(RequirementAttachmentService.class);
        }

        @Bean
        RequirementController front(RequirementService service, RequirementAttachmentService files) {
            return new RequirementController(service, files);
        }

        @Bean
        RequirementAdminController admin(RequirementService service, RequirementAttachmentService files) {
            return new RequirementAdminController(service, files);
        }
    }

    @BeforeEach
    void setup() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(Config.class);
        context.refresh();
        authorization = context.getBean(AuthorizationProvider.class);
        service = context.getBean(RequirementService.class);
        tokens = context.getBean(JwtTokenProvider.class);
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean(FilterChainProxy.class))
                .build();
    }

    @AfterEach
    void cleanup() {
        context.close();
    }

    String token(List<String> roles, List<String> permissions) {
        when(authorization.load(2L)).thenReturn(new AuthorizationProvider.Authorization(0, true, roles, permissions));
        return "Bearer " + tokens.generateToken(2L, "test", "test@example.com", "USER", 0, 0);
    }

    @Test
    void anonymousCannotReadFrontOrBackOffice() throws Exception {
        mvc.perform(get("/api/requirements/statistics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/requirements/statistics")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void authenticatedUserCanReadOnlyFrontEndpoint() throws Exception {
        String token = token(List.of("USER"), List.of());
        when(service.statistics(false)).thenReturn(Map.of("DRAFT", 1L));
        mvc.perform(get("/api/requirements/statistics").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.DRAFT").value(1));
        mvc.perform(get("/api/admin/requirements/statistics").header("Authorization", token))
                .andExpect(status().isForbidden());
        verify(service, never()).statistics(true);
    }

    @Test
    void customRoleWithBackOfficeAccessStillCannotManageRequirements() throws Exception {
        String token = token(List.of("EDITOR"), List.of("admin:access", "requirement:manage"));
        mvc.perform(get("/api/admin/requirements/statistics").header("Authorization", token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/requirements/members").header("Authorization", token))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void superAdminCanManageAndConflictsUseUnifiedEnvelope() throws Exception {
        String token = token(List.of("SUPER_ADMIN"), List.of("admin:access"));
        when(service.statistics(true)).thenReturn(Map.of("DRAFT", 2L));
        mvc.perform(get("/api/admin/requirements/statistics").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.DRAFT").value(2));
        when(service.detail(99L, true)).thenThrow(new RequirementException(409, "工单已更新，请刷新后重试"));
        mvc.perform(get("/api/admin/requirements/99").header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    void ordinaryAndCustomAdministratorsWithReadPermissionCanReadRequirements() throws Exception {
        for (String role : List.of("ADMIN", "READER")) {
            String token = token(List.of(role), List.of("admin:access", "requirement:read"));
            when(service.statistics(true)).thenReturn(Map.of("DRAFT", 3L));
            mvc.perform(get("/api/admin/requirements/statistics").header("Authorization", token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.DRAFT").value(3));
        }
    }
}
