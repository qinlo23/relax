# 后端架构设计

| 属性     | 值         |
| -------- | ---------- |
| 状态     | 已批准     |
| 负责人   | 仓库 Owner |
| 创建时间 | 2026-12-24 |
| 更新时间 | 2026-12-24 |
| 适用版本 | 全部       |

## 1. 背景与目标

relax 后端基于 Java 25、Spring Boot 4.1 与 Maven 多模块构建，采用「公共模块 + 业务模块 + 启动模块」三层组织。本文档面向后端开发者，说明模块划分、包结构与单模块分层，用于确定新代码的落点与依赖方向。

## 2. 顶层结构

```text
backend/
├── pom.xml            # 父 POM：聚合构建、统一依赖版本
├── common/            # 公共模块（10 个），仅聚合构建，不向业务传递整套依赖
├── start/             # 启动模块：组装依赖并打包可运行应用
├── business/          # 业务模块：admin、ai、caishen、price、requirement、user
├── .database/         # 数据库脚本：relax.sql 基线 + version/ 增量脚本
├── .dockerignore
├── Dockerfile
└── AGENTS.md
```

根 POM 的 `modules` 只声明 `common`、`start`、`business` 三个聚合模块，版本号通过 `${revision}`（0.0.1）统一管理。废弃代码（mango、pitaya 等历史模块）位于仓库根 `.rubbish/`，未纳入 Maven reactor。

## 3. 公共模块

公共模块统一位于 `backend/common/`，包名为 `com.relax.common.<module>`。职责与依赖边界见 [公共模块架构说明](../spec/common-module-architecture.md)，模块清单如下：

| 模块             | 职责                                                          |
| ---------------- | ------------------------------------------------------------- |
| common-core      | Result、ResultStatus、ResultPage、PageDTO、基础异常、正则工具 |
| common-exception | 全局异常处理、/error 统一响应                                 |
| common-web       | MVC/CORS 配置、Jackson 序列化、OpenAPI/Knife4j 配置           |
| common-security  | JWT、用户上下文、SecurityFilterChain 与 URL 权限规则          |
| common-mybatis   | 数据访问配置、分页转换                                        |
| common-mail      | 通用邮件发送                                                  |
| common-cache     | 缓存与 Redis 配置及实现                                       |
| common-mq        | 消息队列配置、RabbitMQ 实现                                   |
| common-oss       | 对象存储接口、MinIO 实现                                      |
| common-log       | @OperationLog 注解、切面、traceId                             |

公共模块不依赖业务模块，禁止表中未列出的公共模块互相依赖。

## 4. 业务模块

业务模块位于 `backend/business/<name>/`，包名为 `com.relax.<name>`，目前包含：

| 模块        | 职责                                                  |
| ----------- | ----------------------------------------------------- |
| user        | 用户、角色（RoleDO/RoleMapper）、登录数据             |
| admin       | 后台管理（内容、菜单、轮播、角色/用户管理、授权审计） |
| ai          | AI 对话、会话、消息、Skill 注册与执行                 |
| price       | 价格追踪、进程内布隆过滤器                            |
| requirement | 需求工单（提交、流转、评论、附件）                    |
| caishen     | 财神理财（客户端、Spring AI、调度）                   |

## 5. 单模块分层

每个业务模块内部按职责分层，以 admin 为例：

```text
business/admin/src/main/java/com/relax/admin/
├── controller/        # REST 控制器（薄层，不写业务逻辑）
├── service/           # 业务接口
│   └── impl/          # 业务实现
├── mapper/            # MyBatis-Plus Mapper
├── domain/
│   ├── entity/        # 数据库实体（*DO）
│   ├── dto/           # 入参对象（*DTO）
│   ├── vo/            # 出参对象（*VO）
│   ├── query/         # 查询条件
│   └── pojo/          # 其他领域对象
├── convert/           # MapStruct 转换器（部分模块用 mapstruct/）
├── config/            # 模块配置
├── constant/          # 常量
└── scheduler/         # 定时任务（按需）
```

分层依赖方向为 `controller → service → mapper`，禁止反向或跨层调用。资源文件位于 `src/main/resources/`（含 `mapper/*.xml`），测试位于 `src/test/java/`。

> admin 使用 `convert/` 包，ai/user/caishen 使用 `mapstruct/` 包，均为 MapStruct 转换器，功能一致。

## 6. 数据库脚本

- 固定基线：`backend/.database/relax.sql`
- 增量变更：`backend/.database/version/YYYYMMDD_NN_description.sql`
- 脚本说明：`.docs/database/README.md`

探索性开发允许调整方案，但保留上述目录约定，不重建历史数据库快照。

## 7. 启动与中间件

启动类为 `com.relax.StartApplication`（`start/src/main/java/com/relax/StartApplication.java`）。`start` 模块显式组装业务与所需公共模块，运行配置位于 `start/src/main/resources/`（`application.yaml`、`application-dev.yml`、`bootstrap.yml`）。

本地启动依赖 MySQL、Redis、Nacos、MinIO；RabbitMQ 仅在启用对应能力时使用；AI 能力依赖 Spring AI（DeepSeek）配置。各中间件的 Compose 配置位于仓库根 `docker/`。

## 8. 变更历史

| 日期       | 内容                       | 负责人 |
| ---------- | -------------------------- | ------ |
| 2026-12-24 | 按当前代码结构重写架构说明 | —      |
