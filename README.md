# relax（猫头鹰）

![一念神魔](.docs/assets/一念神魔.png)

relax 是一个全栈项目，包含 Java 后端与 Vue 3 前端。后端基于 Spring Boot 4.1 与 Java 25，覆盖用户认证、AI 对话、价格追踪与后台管理；前端基于 Vue 3 + TypeScript + Vite，使用 pnpm workspace 管理单应用与 UI 主题包。

## 后端

通用能力沉淀在 `common/` 下的独立公共模块，由 `start` 组装并启动，业务模块位于 `business/` 下，包括 `user`、`admin`、`ai`、`price` 和 `caishen`。

### 技术栈

| 类别           | 技术                                               |
| -------------- | -------------------------------------------------- |
| 基础           | Java 25、Spring Boot 4.1、Maven 多模块             |
| 数据库与中间件 | MyBatis-Plus、MySQL、Redis、RabbitMQ、MinIO、Nacos |
| AI             | Spring AI（DeepSeek）                              |
| 接口文档       | Knife4j                                            |

### 快速开始

```bash
mvn clean package -DskipTests
java -jar start/target/start-0.0.1.jar
```

启动前需要准备 MySQL、Redis、Nacos、MinIO；当前日志只输出，不依赖 RabbitMQ。连接配置默认通过 Nacos 导入。

## 前端（Kite Studio）

Vue 3 + TypeScript + Vite 前端，使用 pnpm workspace 管理单应用与 UI 主题包。

### 结构

```text
frontend/
├── apps/web/          # 单应用：前台 /、后台 /admin，按 core/modules/shared/layouts 分层（含 tests/）
├── packages/ui/       # 公共样式与主题系统（不含业务组件与业务图片）
└── tsconfig.base.json
```

使用 Node.js 22.12+（推荐 24）、pnpm 11.25.0。首次使用可执行 `npm install --global pnpm@11.25.0` 安装包管理器。以下命令均在 `frontend/` 目录执行。

### 开发与构建

```bash
pnpm install --frozen-lockfile
pnpm dev           # 启动单应用，端口 5173
pnpm type-check    # 检查应用和共享包
pnpm build         # 生成 dist/web
pnpm preview       # 单应用预览，端口 5179
```

统一访问前台 / 和后台 /admin；/api 代理到 127.0.0.1:8080。
前后台共享构建和路由入口，分别维护登录及主题存储。
跨前后台导航重新加载页面，以文档生命周期隔离权限缓存、请求与认证事件；各自内部使用 SPA 导航。

后台未登录跳转 /admin/login，认证后恢复有权限的目标页，或进入第一个有权限的页面。
前后台可共用 Java 后端账号和 /api，但分别登录并获得不同 token。
web 使用 kite*front*_ 存储，admin 使用 kite*admin*_ 存储；退出和 401 仅影响当前应用。
同一应用的多个标签页仍同步退出，不同应用互不影响。
没有后台权限显示无权限页。登录后保留在当前应用，不提供固定的前后台互跳入口。

### 依赖与边界

只维护根目录的 pnpm-lock.yaml；内部依赖使用 workspace:\*。
给指定应用添加依赖，例如 `pnpm --filter @kite/web add <包名>`。
源码直接使用的依赖必须在所属包声明；Vue、Element Plus 由应用提供给共享包。
共享包只通过 package.json exports 暴露入口，不单独发布或预编译。
@/ 只指向当前应用；共享包不得反向引用 apps。
HTTP、认证、权限放在 `apps/web/src/core/`，共享类型、共享静态资源与公共读取接口放在 `apps/web/src/shared/`，后台管理增删改接口留在 `admin` 模块。

### 验证

```bash
pnpm exec playwright install chromium
pnpm build
pnpm preview              # 保持运行
# 另一个终端：
pnpm test:permissions
```

检查使用模拟 API，无需运行后端，也不会修改真实账号。

### Nginx 部署

将 dist/web 放到 docker/nginx/dist/web，Compose 将 dist 挂载到 /usr/share/nginx/html。
所有页面（含 /admin 深层地址）统一回退 web/index.html，缺失构建资源返回 404。
修改 Nginx 配置后先执行 nginx -t，通过后再重载。

认证界面及表单逻辑归属 `apps/web/src/modules/auth`，由前台登录弹窗和后台登录页共用；`packages/ui` 仅提供主题与样式系统，不依赖认证与业务资源。主题初始化由应用传入存储键。

前台统一使用 FrontLayout，通过路由 meta 的 showFooter 和 contentMode 控制页脚及全屏内容模式；Hero 保留在首页。后台公共骨架统一由 AdminLayout 承载，dashboard 为无组件路由分组，业务 URL 保持不变。

## 代码格式化

```bash
mvn spotless:apply   # 格式化全部代码
mvn spotless:check   # 仅检查格式是否合规（可接入 CI）
```

## 文档

- [文档中心](.docs/README.md)
- [数据库脚本与维护说明](.docs/database/README.md)
- [需求工单](.docs/requirement/README.md)
- [Docker 部署](.docs/devops/docker.md)
