# 需求工单

前台入口 `/requirements`，后台入口 `/admin/dashboard/requirements`。复用现有登录，普通用户只处理本人需求；后台按 `requirement:*` 业务权限授权，默认 `ADMIN` 与 `SUPER_ADMIN` 可处理；支持自定义角色按需授权，不新增固定开发人员角色。

## 启用

1. 在现有业务数据库依次执行 `../../backend/.database/version/20261206_01_requirement.sql`、`../../backend/.database/version/20261206_02_rbac_admin_audit.sql`，均只执行一次。第二个脚本新增普通管理员、工单权限与授权审计。
2. 正常构建并启动 start 应用，复用现有登录配置，由上帝管理员分配普通管理员或自定义业务角色。
3. MinIO 凭据需有创建及读写 `requirement-private` 桶、读取桶策略的权限。模块首次上传时创建该桶，存在任何桶策略时拒绝附件操作，保证工单附件使用私有存储。附件下载重新鉴权，签发 120 秒有效且强制下载的链接。

原始描述创建后不可覆盖。正式内容可保存草稿，发布版本永久保留；发布后提出人确认当前版本才能进入评估。已确认后的正文或标题变更需要说明原因，重新确认、评估后继续。验收失败返回开发中，终态不可修改。

四类独立数据：工单主表、正式版本表、沟通与生命周期记录表、附件表。记录通过 kind 区分确认、开发、验收、评论和事件；状态修改、记录和附件绑定在同一事务中。修改请求携带 revision；确认、验收还携带 versionNumber，冲突返回 HTTP 409 和统一 Result。

口头登记必须关联有效提出人并填写原因，可补录实际开始时间；业务时间与系统登记时间分别保留。管理员不能代替其他提出人确认或验收。评论不会修改正式内容，关闭后全部只读。

附件限制：每次最多 5 个，每个最多 10MB，支持 PNG、JPEG、WebP、PDF、UTF-8 TXT、DOCX、XLSX。服务端校验扩展名及文件特征，未绑定附件超过 24 小时失效，由每小时任务清理。

## 验证

- 后端：`cd backend && mvn -pl business/requirement -am test`，使用 H2 的 MySQL 模式验证事务与版本冲突，HTTP 测试使用真实认证过滤链。
- 前端：`cd frontend && pnpm type-check && pnpm build`。
- 浏览器：先运行 `pnpm preview`，再执行 `pnpm test:requirements`。首次使用执行 `pnpm exec playwright install chromium`。测试只模拟 HTTP，不修改真实数据；截图输出到 `frontend/tests/artifacts/`。
- 现有后台权限回归：`pnpm test:permissions`。

首期不包含消息通知、独立统计页、看板、按开发负责人划分的数据范围或终态恢复。统计与待办集成到工单列表。

权限细分、负责人能力、账号保护及授权审计规则见 [`../RBAC.md`](../RBAC.md)；仅有查看权限不能上传附件或执行后台写入动作。
