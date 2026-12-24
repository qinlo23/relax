# 后端编码规范

| 属性     | 值         |
| -------- | ---------- |
| 状态     | 已批准     |
| 负责人   | 仓库 Owner |
| 创建时间 | 2026-12-24 |
| 更新时间 | 2026-12-24 |
| 适用版本 | 全部       |

## 1. 背景与目标

本文档汇总后端 Java 代码的命名、格式、接口、数据库与测试约定，供开发与代码评审使用。详细规则以 `.agents/skills/backend-*` 系列 SKILL 为准，本文档提供速查与项目实际差异。

## 2. 命名规范

| 对象   | 规范                     | 示例                                    |
| ------ | ------------------------ | --------------------------------------- |
| 类名   | UpperCamelCase           | `UserController`、`OrderService`        |
| 接口名 | UpperCamelCase           | `UserRepository`                        |
| 方法   | lowerCamelCase，动词开头 | `getUserById`、`listOrders`、`saveUser` |
| 变量   | lowerCamelCase           | `userName`、`orderList`                 |
| 常量   | CONSTANT_CASE            | `MAX_RETRY_COUNT`                       |
| 包名   | 全小写点分隔             | `com.relax.admin.controller`            |
| 实体   | `*DO` 后缀               | `FeatureDO`、`UserDO`                   |
| 入参   | `*DTO` 后缀              | `FeatureDTO`、`UserCreateDTO`           |
| 出参   | `*VO` 后缀               | `FeatureVO`、`RoleVO`                   |
| 转换器 | `*Convert`               | `FeatureConvert`                        |
| 测试类 | `*Test` 后缀             | `AuthorizationAuditSecurityTest`        |

## 3. 代码格式

- 4 空格缩进，禁止 Tab；UTF-8 编码；单行不超过 120 字符；K&R 大括号风格。
- 使用 Spotless 统一格式化：`mvn spotless:apply`（格式化）、`mvn spotless:check`（检查，可接 CI）。
- 注释使用中文，标识符使用英文；公共 Controller/Service 补充 Javadoc。
- 禁止提交被注释掉的代码，依赖 Git 历史。

## 4. OOP 规约

- 覆写方法必须加 `@Override`。
- 包装类型比较用 `equals()`，不用 `==`。
- POJO 布尔字段不加 `is` 前缀（避免与 getter 冲突）。
- 单一职责、依赖接口、接口隔离。

## 5. 接口设计

- Controller 返回 `Result<T>`（common-core），分页返回 `ResultPage`。
- 当前用户信息从安全上下文获取，禁止从请求参数直接取 userId 判定身份。
- REST 控制器自动带 `/api` 前缀；公开接口需在 common-security 的 URL 规则中放行。
- 全局异常统一由 common-exception 的 `@RestControllerAdvice` 处理，Controller 不 try-catch 业务异常。
- 权限校验必须落实到后端接口，不能只在前端拦截。

## 6. 数据库规范

- 表字段 snake_case，实体字段 lowerCamelCase 映射。
- 使用 MyBatis-Plus `LambdaQueryWrapper` / `LambdaUpdateWrapper`，禁止字符串拼接字段名。
- 实体类与表对应，Mapper 与实体分离，分页统一转 `ResultPage`。
- SQL 使用 `#{}` 参数化，禁止 `${}` 拼接；禁止 `SELECT *`。

## 7. 测试

- 使用 JUnit 5 + Spring Boot Test + Mockito，类名 `*Test`。
- 运行：`mvn test -pl business/<module> -am`。
- 无强制覆盖率门槛，权限边界与关键业务行为必须补充测试。

## 8. 相关文档

- [backend-api-design](../../.agents/skills/backend-api-design/SKILL.md)
- [backend-code-standards](../../.agents/skills/backend-code-standards/SKILL.md)
- [backend-database-design](../../.agents/skills/backend-database-design/SKILL.md)
- [backend-security](../../.agents/skills/backend-security/SKILL.md)
- [backend-logging](../../.agents/skills/backend-logging/SKILL.md)
- [backend-testing](../../.agents/skills/backend-testing/SKILL.md)
- [backend-git-workflow](../../.agents/skills/backend-git-workflow/SKILL.md)
