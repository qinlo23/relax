# 后端贡献指南

## 项目概述

relax 后端基于 Java 25、Spring Boot 4.1 与 Maven 多模块构建，统一包名前缀 `com.relax`。代码分三层组织：`common/` 公共模块、`start/` 启动模块、`business/` 业务模块。整体架构见 `.docs/designs/backend-architecture.md`。

## 模块结构

- `common/`：10 个公共模块（common-core、common-exception、common-web、common-security、common-mybatis、common-mail、common-cache、common-mq、common-oss、common-log）。职责与依赖边界见 `.docs/spec/common-module-architecture.md`。
- `business/`：业务模块 `user`、`admin`、`ai`、`price`、`requirement`、`caishen`，包名 `com.relax.<module>`。
- `start/`：启动模块，组装业务与公共模块，入口 `com.relax.StartApplication`。
- `.database/`：数据库脚本（`relax.sql` 固定基线 + `version/YYYYMMDD_NN_description.sql` 增量脚本）。
- `.rubbish/`：废弃代码（mango、pitaya 等历史模块），未纳入 Maven reactor，禁止新增依赖。

## 单模块分层

`business/<name>/src/main/java/com/relax/<name>/` 下分层：

- `controller`（薄层）→ `service`（含 `impl`）→ `mapper`（MyBatis-Plus）
- 数据对象在 `domain/`：`entity` 为 `*DO`、`dto` 为 `*DTO`、`vo` 为 `*VO`、`query` 查询条件、`pojo` 其他领域对象
- MapStruct 转换器在 `convert/` 或 `mapstruct/`（两者等价，跟随模块现有命名）
- 其余按需：`config/`、`constant/`、`scheduler/`

新增业务模块时：在 `backend/pom.xml` 的 `business` 聚合模块下登记，并在 `start` 模块 `pom.xml` 中组装依赖。

## 构建、测试与启动

```bash
mvn clean package -DskipTests              # 全量构建，跳过测试
mvn test -pl business/<module> -am         # 测试指定模块及其依赖
java -jar start/target/start-0.0.1.jar     # 启动（默认 profile dev）
```

- 本地启动依赖 MySQL、Redis、Nacos、MinIO；RabbitMQ、Spring AI（DeepSeek）按需。
- 中间件 Compose 配置在仓库根 `docker/`。

## 编码规范

- 4 空格缩进、UTF-8；注释中文、标识符英文；公共 Controller/Service 补 Javadoc。
- Spotless 统一格式化：`mvn spotless:apply`（格式化）、`mvn spotless:check`（检查）。
- 命名：类名 UpperCamelCase，方法/变量 lowerCamelCase，常量 CONSTANT_CASE；沿用 `DO`/`DTO`/`VO`/`Mapper`/`Convert` 后缀。
- Controller 返回 `Result<T>`（common-core），分页返回 `ResultPage`；用户信息取自安全上下文（CurrentUserContext），权限校验落实到后端接口。
- 查询用 MyBatis-Plus `LambdaQueryWrapper` / `LambdaUpdateWrapper`；SQL 用 `#{}` 参数化。
- 详细速查见 `.docs/designs/backend-conventions.md`，权威规则见 `.agents/skills/backend-*` 系列 SKILL。

## 测试规范

- 使用 JUnit 5 + Spring Boot Test + Mockito，类名 `*Test`，放 `src/test/java`。
- 运行 `mvn test -pl <module> -am`。
- 无强制覆盖率门槛；权限边界与核心业务逻辑必须补充测试。

## 数据库约定

- 固定基线 `backend/.database/relax.sql`；后续变更统一新增到 `backend/.database/version/YYYYMMDD_NN_description.sql`。
- 说明文档见 `.docs/database/README.md`。

## 提交与合并请求

- 提交用简洁中文总结，多改动时用 `1. 2.` 编号，例如 `1. 功能A， 2. 修复B`。
- PR 说明目的、变更摘要、验证命令；行为变更时同步更新相关文档、DDL 或 ADR；界面改动附截图。
- 凭据走环境配置或 Nacos，禁止提交到仓库。
- 每次更新后，用简洁话语总结到 `.docs/version.md`。

## Agent 专属说明

- 新增业务模块前先读 `.docs/designs/backend-architecture.md` 与 `.docs/spec/common-module-architecture.md`，并登记根 `pom.xml` 与 `start` 模块。
- 重大架构决策在 `.docs/adr/` 新增 ADR；现有 ADR 见该目录。
- REST 控制器自动带 `/api` 前缀；公开接口需在 common-security 的 URL 规则中放行。
