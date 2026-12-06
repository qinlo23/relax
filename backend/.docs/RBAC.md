# 用户、角色与后台权限

角色、权限及授权审计归 user 模块维护，admin 暴露管理接口。common-security 通过 AuthorizationProvider 加载当前数据库授权，不依赖业务模块。

## 三种内置角色

| 编码 | 定位 | 授权方式 |
| --- | --- | --- |
| SUPER_ADMIN | 上帝管理员 | 自动获得完整业务权限，独占角色管理、角色分配、权限配置、授权审计 |
| ADMIN | 普通管理员 | 默认工作台与完整工单处理，上帝管理员可调整其业务权限 |
| USER | 普通用户 | 无默认后台权限，保留前台登录及本人数据能力 |

三个内置角色不可删除、禁用或修改编码，允许修改展示名称和描述。ADMIN 的权限可配置；SUPER_ADMIN 和 USER 的权限不可在角色页重配。自定义角色初始无权限，用户可关联多个角色，启用角色的权限取并集。

业务接口、菜单、路由和按钮按权限控制，授权管理始终校验 SUPER_ADMIN 身份。角色名和 JWT 中旧的 role 展示字段不作为授权来源。权限目录由代码和版本 SQL 维护，不提供任意权限字符串的创建接口；保留的 role、authorization、authorization-audit 权限不能委派，后端也不会为非上帝管理员加载这些保留权限。

## 账号边界

获得用户管理权限的普通管理员只能修改普通用户账号。绑定 SUPER_ADMIN、ADMIN，或绑定具有 admin:access 的自定义角色的账号均受保护；即使对应角色被禁用，保护仍保留。用户列表返回 manageable 字段，前端隐藏受保护账号的编辑、封禁、删除、重置密码操作；服务端再次校验，覆盖修改邮箱等间接接管路径。

只有上帝管理员能指定用户角色；其他管理员创建账号只能得到 USER。个人中心仍允许用户维护自己的资料和凭据，不能修改角色和权限。

授权修改与账号管理在事务内锁定同一 SUPER_ADMIN 角色行，防止并发提权与账号修改交错，并保护最后一个有效上帝管理员。角色或权限变更同步递增受影响账号的 auth_version；JWT 授权版本不匹配、账号封禁或账号删除都使受保护请求返回 401。既有 Redis Token 版本及登出黑名单继续生效。

## 工单业务权限

| 权限 | 能力 |
| --- | --- |
| requirement:read | 列表、统计、详情、版本历史、附件下载 |
| requirement:create | 创建和代登记工单 |
| requirement:organize | 整理草稿、发布版本、发起确认 |
| requirement:assign | 优先级、需求负责人 |
| requirement:plan | 评估、工作量、排期、开发负责人 |
| requirement:develop | 开始开发、开发进度、提交验收 |
| requirement:close | 驳回和取消 |
| requirement:comment | 后台评论和补充说明 |

操作授权自动补齐同模块 read 权限及 admin:access。清空权限会撤回后台授权，不保留隐式管理员业务权限。默认 ADMIN 获得以上八项工单权限、admin:access、dashboard:read，不默认获得用户、内容或设置管理权限。

后台权限作用于全部工单，不增加“只能处理分配给我”的数据范围。前台仍只访问本人需求；确认和验收必须由提出人操作，后台权限不允许代确认或代验收。需求负责人必须有有效整理权限，开发负责人必须有有效开发权限，候选能力按多角色权限并集计算。负责人失效后保留历史名称，后续相关处理要求重新指定有效负责人。只读工单权限不能使用后台附件上传或写入接口。

## 授权审计

授权成功记录保存在 t_user_authorization_audit，与授权修改在同一事务中写入；记录失败则回滚授权修改。保存角色创建、修改、启用、禁用、删除、角色分配及权限配置的操作人名称快照、目标、前后内容、时间与 traceId。注册默认 USER 分配也留有系统记录。失败操作保留既有操作日志，不产生成功审计记录。

审计不记录密码、令牌或完整请求体，不随目标账号或角色删除而删除。当前不提供修改、删除、导出或自动清理接口。

上帝管理员从 `/admin/dashboard/authorization-audit` 查看记录，可按操作人编号、操作类型、目标类型及编号、日期筛选，并查看前后差异。查询接口为 `GET /api/admin/authorization-audits`，参数 page、size、operatorId、action、targetType、targetId、from、to；日期采用 YYYY-MM-DD，结束日期包含当天。

## 接口补充

- 角色列表和详情增加 permissionsEditable，内置身份保护与权限编辑能力分别表达。
- 用户列表和详情增加 manageable，防止前端猜测账号保护范围。
- 工单成员查询改为 capability=organize 或 capability=develop；返回 organizer、developer 能力标记。
- 工单详情的 actions 同时受当前状态、后台业务权限和提出人身份约束，服务端执行时再次校验。
- 保留已有角色、权限和多角色分配接口；公开首页展示读接口及前台个人功能规则保持原有定义。

## 升级与验证

新库先按当前基线初始化既有 RBAC，既有库不重建基线。依次执行 `backend/database/version/20261206_01_requirement.sql` 和 `backend/database/version/20261206_02_rbac_admin_audit.sql`，均只执行一次。第二个脚本使用 MySQL 客户端的 DELIMITER，在已选中的业务数据库运行；预检查内置角色、权限目录、工单表及 ADMIN 编码冲突，不覆盖自定义同码角色，不提升现有账号。已存在的合法内置 ADMIN 保留原授权。

部署后由上帝管理员向指定账号分配 ADMIN，并按业务调整权限。升级会刷新现有 SUPER_ADMIN 和 ADMIN 的授权版本，需要重新登录。SQL 位置以根贡献指南的 backend/database/version 为准，不再向旧 .database/version 写入新变更。

验证命令：

```sh
cd backend
# Java 25
mvn -pl business/admin,business/requirement,common/common-security -am test
```

```sh
cd frontend
pnpm type-check
pnpm build
pnpm preview
# 另一个终端；首次运行先安装 Chromium：pnpm exec playwright install chromium
pnpm test:permissions
pnpm test:requirements
pnpm test:rbac
```

后端测试覆盖真实关系表和事务、方法授权、HTTP 认证过滤链、审计失败回滚及并发管理员保护；数据库事务测试使用 H2 的 MySQL 模式，不能替代真实 MySQL 升级验证。浏览器测试使用模拟 HTTP，不修改真实账号和业务数据，新增截图位于 frontend/tests/artifacts/rbac-*.png。
