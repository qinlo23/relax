package com.relax.user.service.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.relax.common.exception.BizException;
import com.relax.common.security.*;
import com.relax.user.domain.dto.*;
import com.relax.user.mapper.*;
import com.relax.user.service.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sql.DataSource;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.*;
import org.mybatis.spring.mapper.MapperFactoryBean;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

/** 使用真实关系表、事务和方法授权验证管理员边界。 */
class RbacTransactionTest {
    AnnotationConfigApplicationContext context;
    AuthorizationService authorization;
    AuthorizationAuditService audits;
    RoleService roles;
    JdbcTemplate jdbc;

    @Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    @EnableMethodSecurity(proxyTargetClass = true)
    @Import({AuthorizationService.class, AuthorizationAuditService.class, RoleServiceImpl.class})
    static class Config {
        @Bean
        DataSource dataSource() {
            var data = new JdbcDataSource();
            data.setURL("jdbc:h2:mem:" + UUID.randomUUID()
                    + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000");
            return data;
        }

        @Bean
        DataSourceTransactionManager transactionManager(DataSource source) {
            return new DataSourceTransactionManager(source);
        }

        @Bean
        org.apache.ibatis.session.SqlSessionFactory sqlSessionFactory(DataSource source) throws Exception {
            var factory = new MybatisSqlSessionFactoryBean();
            factory.setDataSource(source);
            var config = new MybatisConfiguration();
            config.setMapUnderscoreToCamelCase(true);
            factory.setConfiguration(config);
            var pagination = new MybatisPlusInterceptor();
            pagination.addInnerInterceptor(new PaginationInnerInterceptor());
            factory.setPlugins(pagination);
            return factory.getObject();
        }

        @Bean
        MapperFactoryBean<AuthorizationMapper> authorizationMapper(
                org.apache.ibatis.session.SqlSessionFactory factory) {
            return mapper(AuthorizationMapper.class, factory);
        }

        @Bean
        MapperFactoryBean<RoleMapper> roleMapper(org.apache.ibatis.session.SqlSessionFactory factory) {
            return mapper(RoleMapper.class, factory);
        }

        @Bean
        MapperFactoryBean<AuthorizationAuditMapper> auditMapper(org.apache.ibatis.session.SqlSessionFactory factory) {
            return mapper(AuthorizationAuditMapper.class, factory);
        }

        static <T> MapperFactoryBean<T> mapper(Class<T> type, org.apache.ibatis.session.SqlSessionFactory factory) {
            var bean = new MapperFactoryBean<>(type);
            bean.setSqlSessionFactory(factory);
            return bean;
        }
    }

    @BeforeEach
    void setup() {
        context = new AnnotationConfigApplicationContext(Config.class);
        authorization = context.getBean(AuthorizationService.class);
        audits = context.getBean(AuthorizationAuditService.class);
        roles = context.getBean(RoleService.class);
        jdbc = new JdbcTemplate(context.getBean(DataSource.class));
        jdbc.execute(
                "CREATE TABLE user_account(id BIGINT PRIMARY KEY,username VARCHAR(64),nickname VARCHAR(64),status INT,auth_version BIGINT,email VARCHAR(100))");
        jdbc.execute(
                "CREATE TABLE user_role(id BIGINT AUTO_INCREMENT PRIMARY KEY,role_code VARCHAR(64) UNIQUE,role_name VARCHAR(100),description VARCHAR(255),built_in BOOLEAN,enabled BOOLEAN,create_time TIMESTAMP,update_time TIMESTAMP)");
        jdbc.execute(
                "CREATE TABLE user_permission(id BIGINT PRIMARY KEY,code VARCHAR(100),name VARCHAR(100),module VARCHAR(100))");
        jdbc.execute(
                "CREATE TABLE user_account_role(user_id BIGINT,role_id BIGINT,UNIQUE(user_id,role_id),FOREIGN KEY(role_id) REFERENCES user_role(id) ON DELETE CASCADE)");
        jdbc.execute(
                "CREATE TABLE user_role_permission(role_id BIGINT,permission_id BIGINT,UNIQUE(role_id,permission_id),FOREIGN KEY(role_id) REFERENCES user_role(id) ON DELETE CASCADE)");
        // H2 treats JDBC string-to-JSON differently; snapshots use CLOB here and MySQL JSON in deployment.
        jdbc.execute(
                "CREATE TABLE t_user_authorization_audit(id BIGINT AUTO_INCREMENT PRIMARY KEY,operator_id BIGINT,operator_name VARCHAR(255),action VARCHAR(64),target_type VARCHAR(32),target_id BIGINT,before_value CLOB,after_value CLOB,trace_id VARCHAR(64),create_time TIMESTAMP)");
        jdbc.execute(
                "INSERT INTO user_account VALUES(1,'super','上帝管理员',0,0,'super@example.com'),(2,'user','用户',0,0,'user@example.com'),(3,'admin','管理员',0,0,'admin@example.com'),(4,'custom','运营',0,0,'custom@example.com'),(5,'target','目标用户',0,0,'target@example.com'),(6,'super2','第二上帝管理员',0,0,'super2@example.com')");
        jdbc.execute(
                "INSERT INTO user_role(id,role_code,role_name,built_in,enabled) VALUES(1,'SUPER_ADMIN','上帝管理员',TRUE,TRUE),(2,'USER','普通用户',TRUE,TRUE),(3,'ADMIN','普通管理员',TRUE,TRUE),(4,'EDITOR','运营',FALSE,TRUE),(5,'READER','只读',FALSE,TRUE)");
        jdbc.execute("ALTER TABLE user_role ALTER COLUMN id RESTART WITH 10");
        jdbc.execute("INSERT INTO user_account_role VALUES(1,1),(2,2),(3,3),(4,4),(5,2)");
        jdbc.execute(
                "INSERT INTO user_permission VALUES(1,'admin:access','后台','后台'),(2,'dashboard:read','工作台','后台'),(3,'requirement:read','工单查看','工单'),(4,'requirement:develop','工单开发','工单'),(5,'feature:read','查看特性','特性'),(6,'role:manage','禁止委派','角色')");
        jdbc.execute("INSERT INTO user_role_permission VALUES(3,1),(3,2),(4,1),(4,5),(5,3)");
        login(1, true);
    }

    @AfterEach
    void cleanup() {
        CurrentUserContext.clear();
        SecurityContextHolder.clearContext();
        context.close();
    }

    static void login(long id, boolean superAdmin) {
        var user = new LoginUser();
        user.setUserId(id);
        CurrentUserContext.setLoginUser(user);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(
                        "test",
                        null,
                        List.of(new SimpleGrantedAuthority(superAdmin ? "ROLE_SUPER_ADMIN" : "ROLE_ADMIN"))));
    }

    int count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    @Test
    void builtInAdminPermissionsAreEditableAndRevokeExistingSessions() {
        var before = authorization.load(3L);
        authorization.replacePermissions(3L, List.of("requirement:develop"));
        var after = authorization.load(3L);
        assertEquals(
                Set.of("admin:access", "requirement:read", "requirement:develop"), new HashSet<>(after.permissions()));
        assertEquals(before.version() + 1, after.version());
        assertEquals(1, count("t_user_authorization_audit"));
        assertTrue(roles.getById(3L).getPermissionsEditable());
        authorization.replacePermissions(3L, List.of());
        assertTrue(authorization.load(3L).permissions().isEmpty());
        login(3, false);
        assertThrows(AccessDeniedException.class, () -> authorization.guardAccountMutation(3L));
    }

    @Test
    void protectedRolesCannotBeReconfiguredDeletedOrDisabled() {
        for (long id : List.of(1L, 2L)) {
            assertThrows(BizException.class, () -> authorization.replacePermissions(id, List.of()));
        }
        for (long id : List.of(1L, 2L, 3L)) {
            assertThrows(BizException.class, () -> roles.deleteById(id));
            assertThrows(BizException.class, () -> roles.updateEnabled(id, false));
        }
        assertEquals(0, count("t_user_authorization_audit"));
    }

    @Test
    void customRolePermissionsUseUnionAndDisabledRolesStopGranting() {
        jdbc.execute("INSERT INTO user_account_role VALUES(4,5)");
        jdbc.execute("INSERT INTO user_role_permission VALUES(4,6)");
        assertEquals(
                Set.of("admin:access", "feature:read", "requirement:read"),
                new HashSet<>(authorization.load(4L).permissions()));
        roles.updateEnabled(5L, false);
        assertFalse(authorization.load(4L).permissions().contains("requirement:read"));
        assertThrows(BizException.class, () -> authorization.replacePermissions(4L, List.of("role:manage")));
    }

    @Test
    void ordinaryAdministratorCannotManageOtherAdministratorsOrDelegate() {
        login(3, false);
        for (long target : List.of(1L, 3L, 4L)) {
            assertThrows(AccessDeniedException.class, () -> authorization.guardAccountMutation(target));
            assertFalse(authorization.canManageAccount(target));
        }
        assertDoesNotThrow(() -> authorization.guardAccountMutation(2L));
        assertThrows(AccessDeniedException.class, () -> authorization.replaceRoles(2L, List.of(3L)));
        assertThrows(AccessDeniedException.class, () -> authorization.replacePermissions(3L, List.of()));
        assertThrows(AccessDeniedException.class, () -> audits.page(new AuthorizationAuditQuery()));
        jdbc.execute("UPDATE user_role SET enabled=FALSE WHERE id=4");
        assertThrows(AccessDeniedException.class, () -> authorization.guardAccountMutation(4L));
    }

    @Test
    void roleLifecycleHasImmutableSnapshotsEvenAfterDeletion() {
        var command = new RoleCreateCommand();
        command.setRoleCode("SUPPORT");
        command.setRoleName("客服");
        long id = roles.create(command);
        roles.updateEnabled(id, false);
        roles.updateEnabled(id, true);
        roles.deleteById(id);
        assertEquals(4, count("t_user_authorization_audit"));
        var page = audits.page(new AuthorizationAuditQuery());
        assertEquals(4, page.getTotal());
        assertEquals("ROLE_DELETE", page.getRecords().getFirst().getAction());
        assertTrue(page.getRecords().getFirst().getBeforeValue().contains("客服"));
        assertFalse(page.getRecords().getFirst().getBeforeValue().contains("password"));
        assertEquals(1L, page.getRecords().getFirst().getOperatorId());
    }

    @Test
    void failingAuditRollsBackPermissionsAndAuthorizationVersion() {
        jdbc.execute(
                "ALTER TABLE t_user_authorization_audit ADD CONSTRAINT reject_permission_audit CHECK(action<>'ROLE_PERMISSIONS')");
        var before = authorization.load(3L);
        assertThrows(
                org.springframework.dao.DataIntegrityViolationException.class,
                () -> authorization.replacePermissions(3L, List.of("requirement:develop")));
        assertEquals(before, authorization.load(3L));
        assertEquals(0, count("t_user_authorization_audit"));
    }

    @Test
    void roleAssignmentAuditAndQueryFilterAreTransactional() {
        authorization.replaceRoles(5L, List.of(2L, 3L));
        var query = new AuthorizationAuditQuery();
        query.setTargetType("USER");
        query.setTargetId(5L);
        query.setOperatorId(1L);
        var page = audits.page(query);
        assertEquals(1, page.getTotal());
        assertEquals("[2]", page.getRecords().getFirst().getBeforeValue());
        assertEquals("[2,3]", page.getRecords().getFirst().getAfterValue());
        assertEquals(1, authorization.load(5L).version());
        query.setTargetId(2L);
        assertTrue(audits.page(query).getRecords().isEmpty());
    }

    @Test
    void simultaneousDemotionsCannotRemoveLastSuperAdministrator() throws Exception {
        jdbc.execute("INSERT INTO user_account_role VALUES(6,1)");
        var ready = new CountDownLatch(2);
        var go = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var results = new ArrayList<Future<Boolean>>();
            for (long target : List.of(1L, 6L))
                results.add(executor.submit(() -> {
                    login(target, true);
                    ready.countDown();
                    go.await();
                    try {
                        authorization.replaceRoles(target, List.of(2L));
                        return true;
                    } catch (BizException error) {
                        return false;
                    } finally {
                        CurrentUserContext.clear();
                        SecurityContextHolder.clearContext();
                    }
                }));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            go.countDown();
            assertNotEquals(
                    results.get(0).get(10, TimeUnit.SECONDS), results.get(1).get(10, TimeUnit.SECONDS));
        }
        assertEquals(1, context.getBean(AuthorizationMapper.class).activeSuperAdmins());
        assertEquals(1, count("t_user_authorization_audit"));
    }

    @Test
    void promotingAccountSerializesAgainstOrdinaryAdminCredentialChanges() throws Exception {
        var promoted = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var updateStarted = new CountDownLatch(1);
        var transactions = new TransactionTemplate(context.getBean(DataSourceTransactionManager.class));
        try (var executor = Executors.newFixedThreadPool(2)) {
            var promotion = executor.submit(() -> {
                login(1, true);
                try {
                    transactions.executeWithoutResult(status -> {
                        authorization.replaceRoles(5L, List.of(3L));
                        promoted.countDown();
                        try {
                            assertTrue(release.await(5, TimeUnit.SECONDS));
                        } catch (InterruptedException error) {
                            throw new IllegalStateException(error);
                        }
                    });
                } finally {
                    CurrentUserContext.clear();
                    SecurityContextHolder.clearContext();
                }
            });
            assertTrue(promoted.await(5, TimeUnit.SECONDS));
            var update = executor.submit(() -> {
                login(3, false);
                updateStarted.countDown();
                try {
                    transactions.executeWithoutResult(status -> {
                        authorization.lock();
                        authorization.guardAccountMutation(5L);
                        jdbc.update("UPDATE user_account SET email='changed@example.com' WHERE id=5");
                    });
                    return false;
                } catch (AccessDeniedException expected) {
                    return true;
                } finally {
                    CurrentUserContext.clear();
                    SecurityContextHolder.clearContext();
                }
            });
            assertTrue(updateStarted.await(5, TimeUnit.SECONDS));
            release.countDown();
            promotion.get(10, TimeUnit.SECONDS);
            assertTrue(update.get(10, TimeUnit.SECONDS));
        }
        assertEquals(
                "target@example.com", jdbc.queryForObject("SELECT email FROM user_account WHERE id=5", String.class));
    }
}
