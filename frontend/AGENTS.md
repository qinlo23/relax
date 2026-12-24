<!-- Monorepo：前后台统一在 apps/web（core/modules/shared/layouts）；packages/ui 保留公共样式与主题系统。统一命令与部署见 README.md。 -->

# Kite Studio — 前端项目指令

## 项目概述

Kite Studio 是一个 **Vue 3 + TypeScript + Element Plus** 前端项目，采用 **Hybrid（按业务模块 + 公共层）** 架构。`apps/web` 统一提供前台 `/` 与后台 `/admin`，内部按 `core/modules/shared/layouts` 分层；`packages/ui` 只保留公共样式与主题系统。业务模块共 10 个：admin、ai、auth、blog、gallery、home、meditation、price、requirement、user。

## 技术栈

| 类别     | 技术                                                    |
| -------- | ------------------------------------------------------- |
| 框架     | Vue 3.5（Composition API + `<script setup lang="ts">`） |
| 语言     | TypeScript 6.x（strict 模式）                           |
| 构建     | Vite 8.x                                                |
| UI 库    | Element Plus 2.x                                        |
| 状态管理 | Pinia 4.x                                               |
| 路由     | Vue Router 5.x                                          |
| HTTP     | Axios                                                   |
| 样式     | SCSS + BEM                                              |
| 图表     | ECharts 6.x + vue-echarts                               |
| Markdown | marked                                                  |

## 项目架构

```
apps/web/src/
├── core/          # 框架级能力（http、router、auth、plugins、config、composables）
├── shared/        # 跨模块复用（components、types、constants、api、静态资源）
├── modules/       # 业务模块（admin、ai、auth、blog、gallery、home、meditation、price、requirement、user）
│   └── <feature>/
│       ├── pages/        # 页面组件
│       ├── components/   # 模块私有组件
│       ├── api/          # API 接口
│       ├── composables/  # 业务逻辑
│       ├── constants/    # 模块常量
│       ├── types/        # 类型定义
│       ├── index.ts      # 模块对外入口
│       └── （按需：store/、utils/、styles/、assets/）
├── layouts/       # 布局骨架（FrontLayout、AdminLayout）
├── App.vue
└── main.ts
```

## 知识库

本项目的领域规范以 **SKILL** 形式组织在 `.agents/skills/` 目录下。遇到以下场景时，请主动查阅对应 SKILL：

| 场景                                        | SKILL                                                                                                                                |
| ------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| 创建组件、设计 Props/Emits、抽取 Composable | [component-guide](../.agents/skills/component-guide/SKILL.md)                                                                        |
| 定义类型、接口、泛型、配置 tsconfig         | [typescript-guide](../.agents/skills/typescript-guide/SKILL.md)                                                                      |
| 创建 API 模块、封装请求、处理错误           | [api-guide](../.agents/skills/api-guide/SKILL.md)                                                                                    |
| 命名文件/变量/组件/CSS 类名                 | [naming-convention](../.agents/skills/naming-convention/SKILL.md)                                                                    |
| 创建业务模块、组织目录结构                  | [project-structure](../.agents/skills/project-structure/SKILL.md)                                                                    |
| 配置 ESLint/Prettier/Stylelint              | [code-style](../.agents/skills/code-style/SKILL.md)                                                                                  |
| Git 提交、分支策略、commit message          | [git-workflow](../.agents/skills/git-workflow/SKILL.md)                                                                              |
| 构建配置、环境变量、依赖管理                | [engineering-toolchain](../.agents/skills/engineering-toolchain/SKILL.md)                                                            |
| 前端架构与编码规范速查                      | [frontend-architecture](../.docs/designs/frontend-architecture.md)、[frontend-conventions](../.docs/designs/frontend-conventions.md) |

## 核心行为准则

### 1. 代码放置规则（强制）

- **新增业务代码** → 只能放在 `apps/web/src/modules/<feature>/` 下
- **框架级能力** → 只能放在 `apps/web/src/core/`（http、router、权限、配置）
- **跨模块复用** → 只能放在 `apps/web/src/shared/`（至少被两个模块使用）
- **禁止** 新增全局 `views/`、`components/`、`api/`、`types/`、`constants/` 等按层目录

### 2. 页面与逻辑分离（强制）

- 页面组件只做展示与协调，**禁止堆积业务代码**
- 业务逻辑放入 `composables/`、`store/` 或 `services/`
- 网络请求必须通过 `api/` 层（经 `core/http` 的 Axios 实例），**禁止在组件中直接调用 Axios**

### 3. 代码风格

- 使用 `<script setup lang="ts">` 语法
- SCSS 必须 `scoped`，使用 BEM 命名
- 使用 `@/` 别名导入，禁止相对路径回溯（`../../../`）
- 优先从模块 `index.ts` 入口导入
- 禁止使用 `any`，优先 `unknown` 或具体类型
- 禁止使用 `@ts-ignore`（用 `@ts-expect-error` 替代）
- 禁止在代码中保留 mock 数据

### 4. 命名速查

| 对象          | 风格                     | 示例                              |
| ------------- | ------------------------ | --------------------------------- |
| Vue 页面      | PascalCase + `Page` 后缀 | `BlogListPage.vue`                |
| Vue 组件      | PascalCase               | `BlogCard.vue`                    |
| Composable    | camelCase + `use` 前缀   | `useBlogDetail.ts`                |
| Store         | dot.case + `.store` 后缀 | `priceItem.store.ts`              |
| 目录/普通文件 | kebab-case               | `user-profile/`、`format-date.ts` |
| 变量/函数     | camelCase                | `getUserInfo`、`isLoading`        |
| 常量          | UPPER_SNAKE_CASE         | `MAX_PAGE_SIZE`                   |
| 类型/接口     | PascalCase               | `UserInfo`、`ArticleVO`           |

### 5. 导入顺序

```typescript
// 1. Vue 核心
import { ref, computed, onMounted } from 'vue';

// 2. 第三方库
import { ElMessage } from 'element-plus';

// 3. 类型导入
import type { ArticleVO } from '@/modules/blog';

// 4. 项目内模块
import { useBlogList } from '@/modules/blog';
import { formatDate } from '@/shared/utils/formatDate';
```

### 6. 验证命令

```bash
pnpm type-check   # 提交前必做：TypeScript 类型检查（vue-tsc）
pnpm build        # 涉及构建配置或新增依赖时执行（类型检查 + vite build）
pnpm dev          # 启动开发服务器（5173）
```

浏览器端权限/功能检查（Playwright）：先 `pnpm exec playwright install chromium`，再 `pnpm preview` 后运行 `pnpm test:permissions`（基于模拟 API）。

## 禁止事项

- ❌ 在 `apps/web/src/core/` 中放业务代码
- ❌ 在组件中直接调用 Axios
- ❌ 使用 `any` 类型
- ❌ 使用 `@ts-ignore`（用 `@ts-expect-error` 替代）
- ❌ 使用拼音命名
- ❌ 使用相对路径回溯（`../../../`）
- ❌ 硬编码颜色值（使用 `_tokens.scss`）
- ❌ 保留 mock 数据或注释中的 mock 数据块
- ❌ 在页面组件中堆积业务逻辑
- ❌ 新增全局按层目录（`views/`、`components/` 等）

## 文件生成规则

- 创建新文件前，先确认它属于哪个模块 / 层级
- 创建新组件时，遵循 [component-guide](../.agents/skills/component-guide/SKILL.md) 中的模板结构
- 创建新 API 模块时，遵循 [api-guide](../.agents/skills/api-guide/SKILL.md) 中的命名和封装规范
- 创建新类型时，遵循 [typescript-guide](../.agents/skills/typescript-guide/SKILL.md) 中的 DTO/VO 模式
- 不主动创建文档文件（`.md`），除非用户明确要求
