package com.relax.requirement;

import static org.junit.jupiter.api.Assertions.*;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.relax.common.security.*;
import com.relax.requirement.domain.dto.*;
import com.relax.requirement.domain.entity.*;
import com.relax.requirement.mapper.*;
import com.relax.requirement.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import javax.sql.DataSource;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.*;
import org.mybatis.spring.mapper.MapperFactoryBean;
import org.springframework.context.annotation.*;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/** 真正执行 SQL 和事务，覆盖生命周期、并发、越权与回滚。 */
class RequirementServiceTest {
    AnnotationConfigApplicationContext context;
    RequirementService service;
    RequirementMapper requirements;
    RequirementVersionMapper versions;
    RequirementAttachmentMapper attachments;

    @Configuration
    @EnableTransactionManagement
    static class Config {
        @Bean
        DataSource dataSource() {
            var data = new JdbcDataSource();
            data.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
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
            var configuration = new MybatisConfiguration();
            configuration.setMapUnderscoreToCamelCase(true);
            factory.setConfiguration(configuration);
            return factory.getObject();
        }

        @Bean
        MapperFactoryBean<RequirementMapper> requirements(org.apache.ibatis.session.SqlSessionFactory factory) {
            return mapper(RequirementMapper.class, factory);
        }

        @Bean
        MapperFactoryBean<RequirementVersionMapper> versions(org.apache.ibatis.session.SqlSessionFactory factory) {
            return mapper(RequirementVersionMapper.class, factory);
        }

        @Bean
        MapperFactoryBean<RequirementRecordMapper> records(org.apache.ibatis.session.SqlSessionFactory factory) {
            return mapper(RequirementRecordMapper.class, factory);
        }

        @Bean
        MapperFactoryBean<RequirementAttachmentMapper> attachments(
                org.apache.ibatis.session.SqlSessionFactory factory) {
            return mapper(RequirementAttachmentMapper.class, factory);
        }

        @Bean
        MapperFactoryBean<RequirementMemberMapper> members(org.apache.ibatis.session.SqlSessionFactory factory) {
            return mapper(RequirementMemberMapper.class, factory);
        }

        static <T> MapperFactoryBean<T> mapper(Class<T> type, org.apache.ibatis.session.SqlSessionFactory factory) {
            var bean = new MapperFactoryBean<>(type);
            bean.setSqlSessionFactory(factory);
            return bean;
        }

        @Bean
        RequirementService service(
                RequirementMapper main,
                RequirementVersionMapper versions,
                RequirementRecordMapper records,
                RequirementAttachmentMapper files,
                RequirementMemberMapper members) {
            return new RequirementService(main, versions, records, files, members);
        }
    }

    @BeforeEach
    void setup() {
        context = new AnnotationConfigApplicationContext(Config.class);
        service = context.getBean(RequirementService.class);
        requirements = context.getBean(RequirementMapper.class);
        versions = context.getBean(RequirementVersionMapper.class);
        attachments = context.getBean(RequirementAttachmentMapper.class);
        var source = context.getBean(DataSource.class);
        new ResourceDatabasePopulator(new FileSystemResource("../../database/version/20261206_01_requirement.sql"))
                .execute(source);
        var jdbc = new JdbcTemplate(source);
        jdbc.execute(
                "CREATE TABLE user_account(id BIGINT PRIMARY KEY, username VARCHAR(64), nickname VARCHAR(64), status INT)");
        jdbc.execute("CREATE TABLE user_role(id BIGINT PRIMARY KEY, role_code VARCHAR(64), enabled INT)");
        jdbc.execute("CREATE TABLE user_account_role(user_id BIGINT, role_id BIGINT)");
        jdbc.execute("CREATE TABLE user_permission(id BIGINT PRIMARY KEY, code VARCHAR(100))");
        jdbc.execute("CREATE TABLE user_role_permission(role_id BIGINT, permission_id BIGINT)");
        jdbc.execute("INSERT INTO user_account VALUES(1,'admin','管理员',0),(2,'requester','提出人',0),(3,'other','其他用户',0)");
        jdbc.execute("INSERT INTO user_role VALUES(1,'SUPER_ADMIN',1)");
        jdbc.execute("INSERT INTO user_account_role VALUES(1,1)");
        login(2, false);
    }

    @AfterEach
    void cleanup() {
        CurrentUserContext.clear();
        SecurityContextHolder.clearContext();
        context.close();
    }

    void login(long id, boolean admin) {
        var user = new LoginUser();
        user.setUserId(id);
        CurrentUserContext.setLoginUser(user);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(
                        "test", "", List.of(new SimpleGrantedAuthority(admin ? "ROLE_SUPER_ADMIN" : "ROLE_USER"))));
    }

    long create() {
        return service.create(
                new CreateRequirementDTO("导出需求", "FEATURE", "原始业务诉求", null, null, false, null, null, List.of()), false);
    }

    RequirementDO item(long id) {
        return requirements.selectById(id);
    }

    RequirementActionDTO command(long id, String text) {
        return new RequirementActionDTO(
                item(id).getRevision(),
                item(id).getPublishedVersion(),
                text,
                "P1",
                1L,
                1L,
                LocalDate.now(),
                LocalDate.now().plusDays(2),
                null,
                null,
                BigDecimal.ONE,
                40,
                List.of());
    }

    RequirementContentDTO content(long id, String features, String reason) {
        return new RequirementContentDTO(
                item(id).getRevision(), "导出需求", "背景", "目标", "业务人员", "报表页", features, "规则", "异常", "可下载正确文件", reason);
    }

    void published(long id) {
        login(1, true);
        service.content(id, content(id, "导出数据", "首次整理"), true);
    }

    void developing(long id) {
        published(id);
        login(2, false);
        service.action(id, "confirm", command(id, null), false);
        login(1, true);
        service.action(id, "assess", command(id, "评估风险"), true);
        service.action(id, "schedule", command(id, "计划说明"), true);
        service.action(id, "start", command(id, null), true);
    }

    @Test
    void lifecycleIncludesFailedAcceptanceAndImmutableOriginal() {
        long id = create();
        developing(id);
        service.action(id, "progress", command(id, "完成接口"), true);
        service.action(id, "deliver", command(id, "交付下载入口"), true);
        login(2, false);
        service.action(id, "return", command(id, "缺少字段"), false);
        assertEquals("DEVELOPING", item(id).getStatus());
        assertNull(item(id).getActualEnd());
        login(1, true);
        service.action(id, "deliver", command(id, "已补充字段"), true);
        login(2, false);
        service.action(id, "accept", command(id, "验收通过"), false);
        assertEquals("COMPLETED", item(id).getStatus());
        assertEquals("原始业务诉求", item(id).getOriginalDescription());
        assertEquals(
                2,
                service.detail(id, false).records().stream()
                        .filter(record -> "ACCEPTANCE".equals(record.getKind()))
                        .count());
        var failure = assertThrows(
                RequirementException.class, () -> service.action(id, "comment", command(id, "关闭后评论"), false));
        assertEquals(409, failure.getStatus());
    }

    @Test
    void importantChangesRequireCurrentVersionConfirmationAndReassessment() {
        long id = create();
        developing(id);
        service.content(id, content(id, "增加导出范围", "业务范围变化"), true);
        assertEquals("CONFIRMING", item(id).getStatus());
        assertEquals(2, item(id).getPublishedVersion());
        assertThrows(RequirementException.class, () -> service.action(id, "deliver", command(id, "不能跳过确认"), true));
        login(2, false);
        var old = command(id, null);
        var stale = new RequirementActionDTO(
                old.revision(), 1, null, null, null, null, null, null, null, null, null, null, List.of());
        assertThrows(RequirementException.class, () -> service.action(id, "confirm", stale, false));
        service.action(id, "confirm", command(id, null), false);
        assertEquals("ASSESSING", item(id).getStatus());
        assertEquals("导出数据", service.detail(id, false).versions().get(1).getFeatures());
    }

    @Test
    void staleRevisionDoesNotDuplicateRecordsAndRejectedActionsRollback() {
        long id = create();
        published(id);
        login(2, false);
        var command = command(id, null);
        service.action(id, "confirm", command, false);
        int count = service.detail(id, false).records().size();
        assertThrows(RequirementException.class, () -> service.action(id, "confirm", command, false));
        assertEquals(count, service.detail(id, false).records().size());
        login(1, true);
        long revision = item(id).getRevision();
        assertThrows(RequirementException.class, () -> service.action(id, "cancel", command(id, ""), true));
        assertEquals(revision, item(id).getRevision());
        assertEquals("ASSESSING", item(id).getStatus());
    }

    @Test
    void outsidersCannotReadMutateOrUseManagementAndUsersCannotSpoofRequester() {
        long id = create();
        login(3, false);
        assertEquals(
                403,
                assertThrows(RequirementException.class, () -> service.detail(id, false))
                        .getStatus());
        assertEquals(
                403,
                assertThrows(RequirementException.class, () -> service.action(id, "cancel", command(id, "越权"), false))
                        .getStatus());
        assertThrows(RequirementException.class, () -> service.list(new RequirementQueryDTO(), true));
        long other = service.create(
                new CreateRequirementDTO("自己的工单", "BUG", "问题", null, 2L, true, "伪造", null, List.of()), false);
        assertEquals(3L, item(other).getRequesterId());
        assertEquals("ONLINE", item(other).getSource());
        assertFalse(RequirementWorkflow.actions("DRAFT", false, true).contains("publish"));
        assertFalse(RequirementWorkflow.actions("CONFIRMING", true, false).contains("confirm"));
    }

    @Test
    void draftsRemainPrivateAndOralRegistrationKeepsActualTimes() {
        login(1, true);
        var actual = LocalDateTime.now().minusHours(1);
        long id = service.create(
                new CreateRequirementDTO("口头登记", "OTHER", "原话", null, 2L, true, "会议沟通后补录", actual, List.of()), true);
        service.content(id, content(id, "尚未发布", null), false);
        assertNotNull(service.detail(id, true).draft());
        login(2, false);
        assertNull(service.detail(id, false).draft());
        assertTrue(service.detail(id, false).versions().isEmpty());
        assertEquals(1L, item(id).getRegistrarId());
        assertEquals(2L, item(id).getRequesterId());
        assertEquals(actual.withNano(0), item(id).getActualStart().withNano(0));
    }

    @Test
    void attachmentBindingChecksOwnerAndRollsBackEntireCreation() {
        var file = new RequirementAttachmentDO();
        var now = LocalDateTime.now();
        file.setRequirementId(0L);
        file.setFileName("test.txt");
        file.setObjectName("test");
        file.setFileSize(5L);
        file.setCreateBy(3L);
        file.setUpdateBy(3L);
        file.setCreateTime(now);
        file.setUpdateTime(now);
        attachments.insert(file);
        assertThrows(
                RequirementException.class,
                () -> service.create(
                        new CreateRequirementDTO(
                                "附件工单", "BUG", "问题", null, null, false, null, null, List.of(file.getId())),
                        false));
        assertEquals(0, requirements.selectCount(null));
        assertEquals(0L, attachments.selectById(file.getId()).getRequirementId());
        assertEquals(0, context.getBean(RequirementRecordMapper.class).selectCount(null));
    }

    @Test
    void concurrentConfirmationOnlyCommitsOnce() throws Exception {
        long id = create();
        published(id);
        var dto = command(id, null);
        var ready = new java.util.concurrent.CountDownLatch(2);
        var go = new java.util.concurrent.CountDownLatch(1);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Integer> confirm = () -> {
                login(2, false);
                ready.countDown();
                go.await();
                try {
                    service.action(id, "confirm", dto, false);
                    return 200;
                } catch (RequirementException conflict) {
                    return conflict.getStatus();
                } finally {
                    CurrentUserContext.clear();
                    SecurityContextHolder.clearContext();
                }
            };
            var first = executor.submit(confirm);
            var second = executor.submit(confirm);
            assertTrue(ready.await(5, java.util.concurrent.TimeUnit.SECONDS));
            go.countDown();
            assertEquals(
                    Set.of(200, 409),
                    Set.of(
                            first.get(10, java.util.concurrent.TimeUnit.SECONDS),
                            second.get(10, java.util.concurrent.TimeUnit.SECONDS)));
        }
        login(2, false);
        assertEquals(
                1,
                service.detail(id, false).records().stream()
                        .filter(record -> "confirm".equals(record.getAction()))
                        .count());
    }

    @Test
    void frontStatisticsAndListNeverIncludeOtherRequesters() {
        long mine = create();
        login(3, false);
        create();
        login(2, false);
        assertEquals(1L, service.statistics(false).get("DRAFT"));
        var query = new RequirementQueryDTO();
        query.setRequesterId(3L);
        assertEquals(
                List.of(mine),
                service.list(query, false).getRecords().stream()
                        .map(RequirementDO::getId)
                        .toList());
        login(1, true);
        assertEquals(2L, service.statistics(true).get("DRAFT"));
    }

    void loginPermissions(long id, String... permissions) {
        var user = new LoginUser();
        user.setUserId(id);
        CurrentUserContext.setLoginUser(user);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(
                        "test",
                        "",
                        java.util.stream.Stream.concat(
                                        java.util.stream.Stream.of("admin:access", "requirement:read"),
                                        java.util.Arrays.stream(permissions))
                                .map(SimpleGrantedAuthority::new)
                                .toList()));
    }

    @Test
    void readOnlyAdminCannotWriteOrBecomeResponsibleWithoutRequiredCapability() {
        long id = create();
        developing(id);
        var jdbc = new JdbcTemplate(context.getBean(DataSource.class));
        jdbc.execute("INSERT INTO user_role VALUES(2,'ADMIN',1)");
        jdbc.execute("INSERT INTO user_account_role VALUES(3,2)");
        jdbc.execute(
                "INSERT INTO user_permission VALUES(1,'admin:access'),(2,'requirement:read'),(3,'requirement:develop'),(4,'requirement:organize')");
        jdbc.execute("INSERT INTO user_role_permission VALUES(2,1),(2,2)");
        loginPermissions(3);
        assertTrue(service.detail(id, true).actions().isEmpty());
        assertFalse(context.getBean(RequirementMemberMapper.class).find(3L).developer());
        assertFalse(context.getBean(RequirementMemberMapper.class).find(3L).organizer());
        long revision = item(id).getRevision();
        assertEquals(
                403,
                assertThrows(
                                RequirementException.class,
                                () -> service.action(id, "progress", command(id, "尝试开发"), true))
                        .getStatus());
        assertEquals(
                403,
                assertThrows(RequirementException.class, () -> service.content(id, content(id, "尝试整理", "原因"), true))
                        .getStatus());
        assertEquals(
                403,
                assertThrows(
                                RequirementException.class,
                                () -> service.create(
                                        new CreateRequirementDTO(
                                                "代登记", "BUG", "问题", null, 2L, false, null, null, List.of()),
                                        true))
                        .getStatus());
        assertEquals(revision, item(id).getRevision());
        jdbc.execute("INSERT INTO user_role VALUES(3,'DEVELOPER',1)");
        jdbc.execute("INSERT INTO user_account_role VALUES(3,3)");
        jdbc.execute("INSERT INTO user_role_permission VALUES(3,3)");
        loginPermissions(3, "requirement:develop");
        assertEquals(
                Set.of("progress", "deliver"),
                new HashSet<>(service.detail(id, true).actions()));
        assertTrue(service.members("other", "develop").stream()
                .anyMatch(member -> member.id().equals(3L)));
        assertTrue(service.members("other", "organize").isEmpty());
        service.action(id, "progress", command(id, "开发说明"), true);
        assertEquals(40, item(id).getProgress());
        assertEquals(
                403,
                assertThrows(RequirementException.class, () -> service.action(id, "cancel", command(id, "尝试关闭"), true))
                        .getStatus());
        jdbc.execute("UPDATE user_role SET enabled=0 WHERE id=2");
        assertFalse(context.getBean(RequirementMemberMapper.class).find(3L).developer());
    }
}
