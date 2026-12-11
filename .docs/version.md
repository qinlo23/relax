## 2026-12-11：公共缓存与消息队列模块改名

- 将 `backend/common/common-rabbitmq` 更名为 `common-mq`，保持 RabbitMQ 作为实际实现并归入 `com.relax.owl.common.mq.provider.rabbitmq`。
- 将 `backend/common/common-redis` 更名为 `common-cache`，保持 Redis 作为实际实现并归入 `com.relax.owl.common.cache.provider.redis`。
- 同步更新根 POM、`common`、`start`、`user` 依赖声明及公共模块架构文档。

## 2026-12-11：前端包结构收敛

- 将 `@kite/contracts` 与 `@kite/platform` 并入 `apps/web`（`src/shared/types/`、`src/shared/api/`、`src/core/http/`、`src/core/auth/`），移除多余共享包。
- 将 `@kite/ui` 中的图片资源迁入 `apps/web/src/shared/assets/`，`packages/ui` 仅保留样式与主题系统。
- 将 `frontend/tests/` 移入 `frontend/apps/web/tests/`，测试脚本与截图产物随应用归位。
- 清理冗余的 `frontend/types/` 声明目录及相关配置引用。

## 2026-12-06：RBAC 完善

- 新增普通管理员 ADMIN，支持按业务配置权限，保留自定义角色与多角色授权。
- 工单接入八项业务权限与负责人能力校验；普通管理员仅可管理普通用户账号。
- 新增持久化授权审计及后台查询页，授权与审计同事务提交，补充并发及越权验证。
- 新增 `backend/database/version/20261206_02_rbac_admin_audit.sql`，启用前执行并重新登录。

## 2026-12-06：

- 新增需求工单前后台模块，支持提交、口头登记、整理确认、评估排期、开发交付、验收返工及历史版本。
- 普通用户仅处理本人需求，上帝管理员统一管理；增加并发校验、操作时间线、评论和私有附件。
- 新增数据库增量脚本 `backend/database/version/20261206_01_requirement.sql`，上线前执行；不新增角色。

## 2026-12-04：

- 登录组件与表单逻辑迁入 auth 业务模块，UI 包解除认证依赖；前台通过路由元信息控制布局，后台骨架统一到 AdminLayout，保留现有地址与权限行为。
